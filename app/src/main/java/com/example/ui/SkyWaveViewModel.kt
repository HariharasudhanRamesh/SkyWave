package com.example.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.SkyWaveApp
import com.example.data.LocalAudioScanner
import com.example.data.StreamDiagnosticsLog
import com.example.data.local.DownloadedTrackEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.RecentSearchEntity
import com.example.data.local.toLikedEntity
import com.example.data.local.toTrackItem
import com.example.model.AccentPreset
import com.example.model.AppFontOption
import com.example.model.AppLanguage
import com.example.model.AudioQuality
import com.example.model.BufferPreset
import com.example.model.CollectionDetail
import com.example.model.CollectionType
import com.example.model.DacDriverMode
import com.example.model.DownloadStatus
import com.example.model.EqPreset
import com.example.model.ExploreGenreChip
import com.example.model.HapticStrength
import com.example.model.HomeSection
import com.example.model.IntegrationStatus
import com.example.model.ListeningStats
import com.example.model.LyricsAnimationStyle
import com.example.model.LyricsProviderMode
import com.example.model.MediaItemType
import com.example.model.MiniPlayerTimelineStyle
import com.example.model.NavbarStyle
import com.example.model.PlaybackMode
import com.example.model.PlayerPreferences
import com.example.model.PlayerVisualStyle
import com.example.model.SearchFilter
import com.example.model.SourceHealth
import com.example.model.StatsRange
import com.example.model.StreamDiagnosticEntry
import com.example.model.StreamSourcePriority
import com.example.model.ThemeMode
import com.example.model.TrackItem
import com.example.model.VideoQuality
import com.example.playback.PlayerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.util.Calendar

data class FeedState(
    val sections: List<HomeSection> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedMood: String = "All"
)

data class SearchUiState(
    val query: String = "",
    val activeFilter: SearchFilter = SearchFilter.ALL,
    val suggestions: List<String> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val exploreChips: List<ExploreGenreChip> = emptyList(),
    val results: List<TrackItem> = emptyList(),
    val isSearching: Boolean = false,
    val isLoadingMore: Boolean = false,
    val canLoadMore: Boolean = false,
    val error: String? = null
)

class SkyWaveViewModel(private val app: SkyWaveApp) : ViewModel() {

    private val dao = app.database.skyWaveDao()
    private val prefsRepo = app.preferencesRepository
    private val innerTube = app.innerTubeClient
    private val downloader = app.downloadManager
    private val backupHelper = app.backupHelper
    val playerController = app.playerController

    val preferences: StateFlow<PlayerPreferences> = prefsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerPreferences())

    val playerState: StateFlow<PlayerUiState> = playerController.state
    val networkStatus: StateFlow<com.example.data.NetworkStatus> = app.networkMonitor.status
    val downloadStatuses: StateFlow<Map<String, DownloadStatus>> = downloader.statusMap
    val activeDownloads: StateFlow<Map<String, TrackItem>> = downloader.activeTracks
    val diagnosticsLog: StateFlow<List<StreamDiagnosticEntry>> = StreamDiagnosticsLog.entries

    val likedTracks: StateFlow<List<TrackItem>> = dao.observeLikedTracks()
        .map { list -> list.map { it.toTrackItem() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val likedIds: StateFlow<Set<String>> = dao.observeLikedIds()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val historyTracks: StateFlow<List<TrackItem>> = dao.observeHistory()
        .map { list -> list.map { it.toTrackItem() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historyEntities: StateFlow<List<com.example.data.local.HistoryTrackEntity>> = dao.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _statsRange = MutableStateFlow(StatsRange.ALL)
    val statsRange: StateFlow<StatsRange> = _statsRange.asStateFlow()

    val listeningStats: StateFlow<ListeningStats> = combine(dao.observeHistory(), _statsRange) { allRows, range ->
        val cutoffMs = range.days?.let { System.currentTimeMillis() - it * 86_400_000L } ?: 0L
        val rows = if (cutoffMs > 0L) allRows.filter { it.playedAt >= cutoffMs } else allRows

        val totalPlays = rows.sumOf { it.playCount }
        val totalMinutes = rows.sumOf { (it.durationSec.coerceAtLeast(180L)) * it.playCount } / 60L
        val topArtists = rows.groupBy { it.artist.ifBlank { "Unknown" } }
            .mapValues { (_, list) -> list.sumOf { it.playCount } }
            .entries.sortedByDescending { it.value }
            .map { it.key to it.value }
        val topAlbums = rows.filter { it.album.isNotBlank() }
            .groupBy { it.album }
            .mapValues { (_, list) -> list.sumOf { it.playCount } }
            .entries.sortedByDescending { it.value }
            .map { it.key to it.value }
        val topTracks = rows.sortedByDescending { it.playCount }.take(10)
            .map { it.toTrackItem() to it.playCount }

        val weekdayBuckets = IntArray(7)
        val dayKeys = mutableSetOf<Int>()
        val cal = Calendar.getInstance()
        rows.forEach { r ->
            cal.timeInMillis = r.playedAt
            val dow = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                else -> 6
            }
            weekdayBuckets[dow] += r.playCount
            dayKeys.add(cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR))
        }

        val personality = when {
            totalPlays >= 50 -> "Audiophile Legend"
            totalPlays >= 20 -> "Late-Night Voyager"
            totalPlays >= 5 -> "Sky Blue Explorer"
            else -> "Wave Starter"
        }
        val musicAge = (18 + (topArtists.size % 14)).coerceIn(18, 35)
        ListeningStats(
            totalPlays = totalPlays,
            totalMinutes = totalMinutes,
            uniqueArtists = topArtists.size,
            uniqueTracks = rows.size,
            topArtists = topArtists,
            topAlbums = topAlbums,
            topTracks = topTracks,
            weekdayCounts = weekdayBuckets.toList(),
            activeDaysCount = dayKeys.size,
            streakDays = dayKeys.size.coerceAtMost(14),
            musicPersonality = personality,
            musicAge = musicAge
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ListeningStats())

    val playlists: StateFlow<List<PlaylistEntity>> = dao.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live playlist cover artwork & track count map: playlistId -> Pair(trackCount, upTo4ThumbnailUrls)
    val playlistMeta: StateFlow<Map<Long, Pair<Int, List<String>>>> = dao.observePlaylists()
        .map { list ->
            withContext(Dispatchers.IO) {
                list.associate { pl ->
                    val tracks = dao.getPlaylistTracksSnapshot(pl.id)
                    val covers = tracks.mapNotNull { it.thumbnailUrl.takeIf { u -> u.isNotBlank() } }.distinct().take(4)
                    pl.id to (tracks.size to covers)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val downloads: StateFlow<List<DownloadedTrackEntity>> = dao.observeDownloads()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _localTracks = MutableStateFlow<List<TrackItem>>(emptyList())
    val localTracks: StateFlow<List<TrackItem>> = _localTracks.asStateFlow()

    private val _homeState = MutableStateFlow(FeedState(isLoading = true))
    val homeState: StateFlow<FeedState> = _homeState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _collectionDetail = MutableStateFlow<CollectionDetail?>(null)
    val collectionDetail: StateFlow<CollectionDetail?> = _collectionDetail.asStateFlow()

    private val _isCollectionLoading = MutableStateFlow(false)
    val isCollectionLoading: StateFlow<Boolean> = _isCollectionLoading.asStateFlow()

    private val _sourceHealth = MutableStateFlow<List<SourceHealth>>(emptyList())
    val sourceHealth: StateFlow<List<SourceHealth>> = _sourceHealth.asStateFlow()

    private val _isCheckingHealth = MutableStateFlow(false)
    val isCheckingHealth: StateFlow<Boolean> = _isCheckingHealth.asStateFlow()

    private val _lastFmStatus = MutableStateFlow(IntegrationStatus.UNCONFIGURED)
    val lastFmStatus: StateFlow<IntegrationStatus> = _lastFmStatus.asStateFlow()

    private val _listenBrainzStatus = MutableStateFlow(IntegrationStatus.UNCONFIGURED)
    val listenBrainzStatus: StateFlow<IntegrationStatus> = _listenBrainzStatus.asStateFlow()

    private var suggestionJob: Job? = null
    private var searchJob: Job? = null
    private var playlistObserveJob: Job? = null
    private var homeLoadJob: Job? = null
    private var cachedAllSections: List<HomeSection> = emptyList()
    private var cachedAllTimestampMs: Long = 0L
    private val moodCache = mutableMapOf<String, List<HomeSection>>()
    // Per-(normalizedQuery, SearchFilter) active session cache for instant 0ms tab switching
    private val searchTabCache = mutableMapOf<Pair<String, SearchFilter>, com.example.model.SearchPage>()
    private var activeContinuationToken: String? = null

    init {
        app.networkMonitor.onReconnected = {
            viewModelScope.launch {
                if (_homeState.value.sections.isEmpty() || _homeState.value.error != null) {
                    loadHome(forceRefresh = true)
                }
            }
        }
        com.example.playback.SkyWaveMediaEngine.isLikedProvider = { id -> id in likedIds.value }
        com.example.playback.SkyWaveMediaEngine.onToggleLikeRequested = { trackId ->
            val current = playerState.value.currentTrack
            if (current != null && current.id == trackId) {
                toggleLike(current)
            }
        }
        viewModelScope.launch {
            dao.observeRecentSearches().collect { rows ->
                _searchState.update { st -> st.copy(recentSearches = rows.map { it.query }) }
            }
        }
        viewModelScope.launch {
            val dynamicChips = innerTube.fetchMoodsAndGenres()
            if (dynamicChips.isNotEmpty()) {
                _searchState.update { st -> st.copy(exploreChips = dynamicChips) }
            }
        }
        viewModelScope.launch {
            preferences.collect { p ->
                playerController.updatePreferences(p)
                if (p.localMusicTreeUri.isNotBlank() && _localTracks.value.isEmpty()) {
                    _localTracks.value = LocalAudioScanner.scanTreeUri(app, p.localMusicTreeUri)
                }
            }
        }
        loadHome(forceRefresh = false)
    }

    fun setStatsRange(range: StatsRange) { _statsRange.value = range }

    fun retryConnectivity() {
        val status = app.networkMonitor.refreshNow()
        if (status.isOnline) {
            loadHome(forceRefresh = true)
        }
    }

    fun loadHome(forceRefresh: Boolean = false) {
        homeLoadJob?.cancel()
        val now = System.currentTimeMillis()
        // Short 5-minute TTL so Live & Broadcasts, Charts & New Releases stay fresh in real time!
        val isCacheFresh = cachedAllSections.isNotEmpty() && (now - cachedAllTimestampMs) < 5 * 60_000L

        if (!forceRefresh && isCacheFresh) {
            // INSTANT 0ms return when tapping "All" after Tamil / Telugu / Hindi!
            _homeState.update {
                it.copy(
                    sections = cachedAllSections,
                    selectedMood = "All",
                    isLoading = false,
                    error = null
                )
            }
            return
        }

        val topArtistHint = listeningStats.value.topArtists.firstOrNull()?.first
            ?: historyTracks.value.firstOrNull()?.artist.orEmpty()

        homeLoadJob = viewModelScope.launch {
            _homeState.update {
                it.copy(
                    selectedMood = "All",
                    isLoading = cachedAllSections.isEmpty() || forceRefresh,
                    error = null
                )
            }

            // Phase 1: Fast priority shelves (Recommended, Live YouTube New Releases, Hits, Tamil)
            innerTube.fetchHomePrioritySections(topArtistHint)
                .onSuccess { priority ->
                    if (_homeState.value.selectedMood != "All") return@onSuccess
                    cachedAllSections = priority
                    cachedAllTimestampMs = System.currentTimeMillis()
                    _homeState.update {
                        it.copy(sections = priority, isLoading = false, error = null, selectedMood = "All")
                    }
                    // Notify users once whenever brand-new YouTube Music releases appear in Home Feed
                    val releaseItems = priority.firstOrNull { it.id == "new_releases" }?.items.orEmpty()
                    if (releaseItems.isNotEmpty()) {
                        com.example.ui.components.SkyWaveNotificationHelper.checkAndNotifyNewReleases(app, releaseItems)
                    }

                    // Phase 2: Silently append discovery, community playlists, Drive, regional & mood shelves
                    val extended = innerTube.fetchHomeExtendedSections(topArtistHint)
                    if (extended.isNotEmpty()) {
                        val merged = (priority + extended).distinctBy { it.id }
                        cachedAllSections = merged
                        cachedAllTimestampMs = System.currentTimeMillis()
                        if (_homeState.value.selectedMood == "All") {
                            _homeState.update { it.copy(sections = merged, isLoading = false) }
                        }
                    }
                }
                .onFailure { e ->
                    if (_homeState.value.selectedMood == "All") {
                        _homeState.update {
                            it.copy(
                                isLoading = false,
                                error = if (it.sections.isEmpty()) e.message ?: "Unable to connect." else null
                            )
                        }
                    }
                }
        }
    }

    fun selectHomeMood(mood: String) {
        if (mood == "All") {
            loadHome(forceRefresh = false)
            return
        }
        homeLoadJob?.cancel()
        val cached = moodCache[mood]
        if (!cached.isNullOrEmpty()) {
            _homeState.update { it.copy(selectedMood = mood, sections = cached, isLoading = false, error = null) }
            return
        }

        homeLoadJob = viewModelScope.launch {
            _homeState.update { it.copy(selectedMood = mood, isLoading = true, error = null) }
            val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            val (query, subtitle) = when (mood) {
                "Tamil" -> "latest tamil hit songs $year anirudh ar rahman" to "Kollywood hits & evergreens"
                "Malayalam" -> "latest malayalam hit songs $year feel good" to "Mollywood melodies & hits"
                "Hindi" -> "latest hindi bollywood hit songs $year" to "Bollywood top charts"
                "Telugu" -> "latest telugu hit songs $year tollywood" to "Tollywood trending"
                "Kannada" -> "latest kannada hit songs $year sandalwood" to "Sandalwood picks"
                "Punjabi" -> "latest punjabi hit songs $year trending" to "Punjabi chartbusters"
                "English" -> "top english pop hit songs $year" to "Global pop & indie"
                "Trending" -> "trending music india $year" to "India's biggest hits"
                "Positive Vibes" -> "positive vibes uplifting feel good songs" to "Brighten your mood"
                "Feel Good" -> "feel good happy songs playlist" to "Instant energy"
                "Chill" -> "chill lofi beats relaxing music" to "Calm & ambient"
                "Melody / Romance" -> "romantic melody love songs tamil malayalam hindi" to "Heartfelt melodies"
                "Workout" -> "workout gym pump high energy songs" to "High BPM power"
                "Party / Energy" -> "party dance bass hit songs" to "Turn up the volume"
                "Focus / Study" -> "deep focus study instrumental lofi" to "Zero distraction flow"
                "Late Night Drive" -> "late night drive vibe songs" to "Midnight cruising"
                "Sad / Soulful" -> "sad soulful emotional songs" to "Deep feels"
                "Devotional / Peaceful" -> "devotional peaceful morning bhajan mantra" to "Serene & spiritual"
                "Videos" -> "official music video tamil malayalam hindi $year" to "Official HD streams"
                else -> mood to "Live catalog"
            }
            val filter = if (mood == "Videos") SearchFilter.VIDEOS else SearchFilter.SONGS
            innerTube.search(query, filter)
                .onSuccess { list ->
                    if (_homeState.value.selectedMood != mood) return@onSuccess
                    val items = list.ifEmpty { innerTube.searchSaavnTracks(query) }
                    if (items.isNotEmpty()) {
                        val built = listOf(HomeSection("mood_$mood", "$mood Mix", subtitle, items, isVideoRow = mood == "Videos"))
                        moodCache[mood] = built
                        _homeState.update { it.copy(sections = built, isLoading = false, error = null) }
                    } else {
                        _homeState.update { it.copy(isLoading = false, error = "No songs found for $mood.") }
                    }
                }
                .onFailure { e ->
                    if (_homeState.value.selectedMood == mood) {
                        _homeState.update { it.copy(isLoading = false, error = e.message) }
                    }
                }
        }
    }

    fun onSearchQueryChange(newQuery: String) {
        _searchState.update { it.copy(query = newQuery, error = null) }
        if (newQuery.isBlank()) {
            activeContinuationToken = null
            _searchState.update {
                it.copy(
                    suggestions = emptyList(),
                    results = emptyList(),
                    isSearching = false,
                    isLoadingMore = false,
                    canLoadMore = false
                )
            }
            return
        }
        suggestionJob?.cancel()
        suggestionJob = viewModelScope.launch {
            delay(280L)
            val sugg = innerTube.fetchSuggestions(newQuery)
            _searchState.update { st -> if (st.query == newQuery) st.copy(suggestions = sugg) else st }
        }
    }

    fun submitSearch(query: String, filter: SearchFilter = _searchState.value.activeFilter) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val cacheKey = clean.lowercase() to filter

        // Persist recent search locally in Room DB
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { dao.upsertRecentSearch(RecentSearchEntity(clean, System.currentTimeMillis())) }
        }

        // Local tab searches on-device audio + offline downloads directly (zero network)
        if (filter == SearchFilter.LOCAL) {
            val allLocal = (_localTracks.value + downloads.value.map { it.toTrackItem() }).distinctBy { it.id }
            val matched = allLocal.filter {
                it.title.contains(clean, ignoreCase = true) ||
                    it.artist.contains(clean, ignoreCase = true) ||
                    it.album.contains(clean, ignoreCase = true)
            }
            activeContinuationToken = null
            _searchState.update {
                it.copy(
                    query = clean,
                    activeFilter = filter,
                    results = matched,
                    isSearching = false,
                    isLoadingMore = false,
                    canLoadMore = false,
                    suggestions = emptyList(),
                    error = if (matched.isEmpty()) "No results found for \"$clean\"" else null
                )
            }
            return
        }

        // Instant 0ms cache hit when switching back between tabs!
        val cachedPage = searchTabCache[cacheKey]
        if (cachedPage != null) {
            activeContinuationToken = cachedPage.continuationToken
            _searchState.update {
                it.copy(
                    query = clean,
                    activeFilter = filter,
                    results = cachedPage.items,
                    isSearching = false,
                    isLoadingMore = false,
                    canLoadMore = !cachedPage.continuationToken.isNullOrBlank(),
                    suggestions = emptyList(),
                    error = null
                )
            }
            return
        }

        activeContinuationToken = null
        _searchState.update { st ->
            st.copy(
                query = clean,
                activeFilter = filter,
                isSearching = true,
                isLoadingMore = false,
                canLoadMore = false,
                suggestions = emptyList(),
                error = null
            )
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            innerTube.searchWithContinuation(clean, filter, continuationToken = null)
                .onSuccess { page ->
                    searchTabCache[cacheKey] = page
                    activeContinuationToken = page.continuationToken
                    _searchState.update {
                        it.copy(
                            results = page.items,
                            isSearching = false,
                            canLoadMore = !page.continuationToken.isNullOrBlank(),
                            error = if (page.items.isEmpty()) "No results found for \"$clean\"" else null
                        )
                    }
                }
                .onFailure { e ->
                    _searchState.update {
                        it.copy(
                            results = emptyList(),
                            isSearching = false,
                            canLoadMore = false,
                            error = e.message ?: "No results found for \"$clean\""
                        )
                    }
                }
        }
    }

    fun loadMoreSearchResults() {
        val st = _searchState.value
        val token = activeContinuationToken
        if (token.isNullOrBlank() || st.isSearching || st.isLoadingMore || st.activeFilter == SearchFilter.LOCAL) return
        val cacheKey = st.query.trim().lowercase() to st.activeFilter
        _searchState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            innerTube.searchWithContinuation(st.query, st.activeFilter, continuationToken = token)
                .onSuccess { page ->
                    val merged = (st.results + page.items).distinctBy { "${it.type}_${it.id}" }
                    val updatedPage = com.example.model.SearchPage(merged, page.continuationToken)
                    searchTabCache[cacheKey] = updatedPage
                    activeContinuationToken = page.continuationToken
                    _searchState.update {
                        it.copy(
                            results = merged,
                            isLoadingMore = false,
                            canLoadMore = !page.continuationToken.isNullOrBlank()
                        )
                    }
                }
                .onFailure {
                    _searchState.update { it.copy(isLoadingMore = false, canLoadMore = false) }
                }
        }
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { dao.deleteRecentSearch(query) }
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { dao.clearRecentSearches() }
        }
    }

    fun setSearchFilter(filter: SearchFilter) {
        val q = _searchState.value.query
        _searchState.update { it.copy(activeFilter = filter) }
        if (q.isNotBlank()) submitSearch(q, filter)
    }

    fun openExploreGenreChip(chip: ExploreGenreChip, onOpenedCollection: () -> Unit) {
        if (!chip.browseId.isNullOrBlank() && chip.browseId != "FEmusic_moods_and_genres") {
            loadRemoteCollection(chip.browseId, chip.title, "", CollectionType.PLAYLIST)
            onOpenedCollection()
        } else {
            submitSearch(chip.query.ifBlank { chip.title }, SearchFilter.ALL)
        }
    }

    fun openItemOrCollection(item: TrackItem, contextList: List<TrackItem>, onOpenedCollection: () -> Unit, onStartedPlayback: () -> Unit) {
        when (item.type) {
            MediaItemType.ALBUM, MediaItemType.PLAYLIST, MediaItemType.ARTIST -> {
                val bId = item.browseId ?: item.id
                val colType = when (item.type) {
                    MediaItemType.ALBUM -> CollectionType.ALBUM
                    MediaItemType.ARTIST -> CollectionType.ARTIST
                    else -> CollectionType.PLAYLIST
                }
                loadRemoteCollection(bId, item.title, item.thumbnailUrl, colType)
                onOpenedCollection()
            }
            MediaItemType.SONG, MediaItemType.VIDEO, MediaItemType.PODCAST -> {
                val playableQueue = contextList.filter {
                    it.type == MediaItemType.SONG || it.type == MediaItemType.VIDEO || it.type == MediaItemType.PODCAST
                }
                playerController.playTrack(item, playableQueue.ifEmpty { listOf(item) }, preferVideo = item.isVideo)
                onStartedPlayback()
            }
        }
    }

    private fun loadRemoteCollection(browseId: String, title: String, thumb: String, type: CollectionType) {
        playlistObserveJob?.cancel()
        _collectionDetail.value = null
        _isCollectionLoading.value = true
        viewModelScope.launch {
            innerTube.fetchCollection(browseId, title, thumb, type)
                .onSuccess { detail -> _collectionDetail.value = detail; _isCollectionLoading.value = false }
                .onFailure { _isCollectionLoading.value = false }
        }
    }

    fun openLocalPlaylist(playlist: PlaylistEntity) {
        playlistObserveJob?.cancel()
        _isCollectionLoading.value = false
        playlistObserveJob = viewModelScope.launch {
            dao.observePlaylistTracks(playlist.id).collect { rows ->
                _collectionDetail.value = CollectionDetail(
                    browseId = "local_${playlist.id}",
                    title = playlist.name,
                    subtitle = "${rows.size} tracks • Local Playlist",
                    description = playlist.description,
                    thumbnailUrl = rows.firstOrNull()?.thumbnailUrl.orEmpty(),
                    type = CollectionType.PLAYLIST,
                    tracks = rows.map { it.toTrackItem() }
                )
            }
        }
    }

    fun closeCollection() { playlistObserveJob?.cancel(); _collectionDetail.value = null }

    /**
     * Generates a real playable Room playlist tailored to a selected AI Mood preset
     * by combining matching local history/liked songs with live YouTube Music results.
     * Automatically syncs to Supabase Cloud via CloudSyncManager's Room observer.
     */
    fun generateAiMoodPlaylist(
        preset: com.example.data.AiMoodPreset,
        onResult: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val hist = dao.getAllHistorySnapshot().map { it.toTrackItem() }
                    val liked = dao.getAllLikedSnapshot().map { it.toTrackItem() }
                    val lang = com.example.data.PersonalizationEngine.analyze(
                        profileName = preferences.value.profileName,
                        stats = listeningStats.value,
                        history = hist,
                        liked = liked
                    ).primaryLanguage
                    val localMatches = com.example.data.SkyWaveAiEngine.filterLocalTracksForMood(preset, hist, liked, maxTracks = 8)
                    val query = com.example.data.SkyWaveAiEngine.buildMoodPlaylistQuery(preset, lang)
                    val liveMatches = innerTube.search(query, SearchFilter.SONGS).getOrNull().orEmpty()
                        .filter { it.type == MediaItemType.SONG || it.type == MediaItemType.VIDEO }
                        .take(16)
                    val combined = (localMatches + liveMatches).distinctBy { it.id }.take(20)
                    if (combined.isEmpty()) error("No tracks found for ${preset.title}")
                    val plName = "${preset.emoji} ${preset.title}"
                    val plId = dao.insertPlaylist(
                        PlaylistEntity(
                            name = plName,
                            description = "AI Mood Mix • $lang • ${combined.size} tracks",
                            coverUrl = combined.firstOrNull()?.thumbnailUrl.orEmpty()
                        )
                    )
                    combined.forEach { t ->
                        dao.insertPlaylistTrack(
                            PlaylistTrackEntity(
                                playlistId = plId,
                                trackId = t.id,
                                title = t.title,
                                artist = t.artist,
                                album = t.album,
                                thumbnailUrl = t.thumbnailUrl,
                                durationSec = t.durationSec,
                                isVideo = t.isVideo
                            )
                        )
                    }
                    "Created \"$plName\" with ${combined.size} tracks!"
                }
            }
            res.onSuccess { msg ->
                Toast.makeText(app, msg, Toast.LENGTH_LONG).show()
            }
            onResult(res)
        }
    }

    fun toggleLike(track: TrackItem) = viewModelScope.launch {
        val nowLiked = if (dao.isLiked(track.id)) {
            dao.deleteLiked(track.id)
            false
        } else {
            dao.upsertLiked(track.toLikedEntity())
            true
        }
        if (playerState.value.currentTrack?.id == track.id) {
            com.example.playback.SkyWaveMediaEngine.notifyLikeStateChanged(nowLiked)
        }
    }

    fun createPlaylist(name: String) = viewModelScope.launch { dao.insertPlaylist(PlaylistEntity(name = name)) }
    fun deletePlaylist(pl: PlaylistEntity) = viewModelScope.launch { dao.clearPlaylistTracks(pl.id); dao.deletePlaylist(pl.id) }
    fun addTrackToPlaylist(playlistId: Long, track: TrackItem) = viewModelScope.launch {
        dao.insertPlaylistTrack(PlaylistTrackEntity(playlistId, track.id, track.title, track.artist, track.album, track.thumbnailUrl, track.durationSec, track.isVideo))
    }

    fun saveQueueAsPlaylist(name: String, tracks: List<TrackItem>) = viewModelScope.launch {
        if (tracks.isEmpty()) return@launch
        val cleanName = name.trim().ifBlank { "SkyWave Queue" }
        val plId = dao.insertPlaylist(PlaylistEntity(name = cleanName, description = "Saved from Up Next (${tracks.size} tracks)"))
        tracks.forEach { track ->
            dao.insertPlaylistTrack(
                PlaylistTrackEntity(plId, track.id, track.title, track.artist, track.album, track.thumbnailUrl, track.durationSec, track.isVideo)
            )
        }
        Toast.makeText(app, "Saved ${tracks.size} tracks to \"$cleanName\"", Toast.LENGTH_SHORT).show()
    }

    fun setLocalMusicFolder(uri: Uri) = viewModelScope.launch {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            app.contentResolver.takePersistableUriPermission(uri, flags)
        }
        val uriStr = uri.toString()
        prefsRepo.setLocalMusicTreeUri(uriStr)
        val scanned = LocalAudioScanner.scanTreeUri(app, uriStr)
        _localTracks.value = scanned
        Toast.makeText(app, "Indexed ${scanned.size} local audio file(s)", Toast.LENGTH_SHORT).show()
    }

    fun downloadTrack(track: TrackItem, forceVideo: Boolean? = null) {
        val status = downloadStatuses.value[track.id]
        if (status is DownloadStatus.Downloading) {
            downloader.cancelDownload(track.id)
        } else {
            val wantVideo = forceVideo ?: track.isVideo
            downloader.downloadTrack(
                track = track,
                audioQuality = preferences.value.audioQuality,
                saveLyrics = preferences.value.autoSaveLyrics,
                downloadVideo = wantVideo,
                videoQuality = preferences.value.videoQuality
            )
        }
    }

    fun cancelDownload(trackId: String) = downloader.cancelDownload(trackId)
    fun pauseDownload(trackId: String) = downloader.pauseDownload(trackId)
    fun resumeDownload(track: TrackItem) = downloader.resumeDownload(
        track = track,
        audioQuality = preferences.value.audioQuality,
        saveLyrics = preferences.value.autoSaveLyrics,
        videoQuality = preferences.value.videoQuality
    )
    fun retryFailedDownload(track: TrackItem) = downloader.retryFailed(
        track = track,
        audioQuality = preferences.value.audioQuality,
        saveLyrics = preferences.value.autoSaveLyrics,
        videoQuality = preferences.value.videoQuality
    )
    fun cleanupDownloadCache(): Int = downloader.cleanupOrphanPartFiles()
    fun cancelAllActiveDownloads() = downloader.cancelAllActive()
    fun deleteDownloadById(trackId: String) {
        downloads.value.firstOrNull { it.id == trackId }?.let { downloader.deleteDownload(it) }
    }

    fun downloadAll(tracks: List<TrackItem>) = downloader.downloadCollection(tracks, preferences.value.audioQuality, preferences.value.autoSaveLyrics)
    fun cancelDownloadAll(tracks: List<TrackItem>) = downloader.cancelCollection(tracks)
    fun deleteDownload(entity: DownloadedTrackEntity) = downloader.deleteDownload(entity)
    fun clearAllDownloads() = downloader.clearAllDownloads(downloads.value)
    fun clearHistory() = viewModelScope.launch { dao.clearHistory() }
    fun clearDiagnostics() = StreamDiagnosticsLog.clear()
    fun exportDiagnosticsReport(): String = StreamDiagnosticsLog.exportReport()

    fun checkSourcesHealth() {
        viewModelScope.launch {
            _isCheckingHealth.value = true
            _sourceHealth.value = innerTube.checkSourcesHealth(preferences.value.customAddonUrl)
            _isCheckingHealth.value = false
        }
    }

    fun exportBackupJson(uri: Uri) = viewModelScope.launch {
        val json = backupHelper.exportJsonBackup()
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                app.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            }.isSuccess
        }
        Toast.makeText(app, if (ok) "Cookie-free backup exported" else "Export failed", Toast.LENGTH_SHORT).show()
        if (ok) {
            com.example.ui.components.SkyWaveNotificationHelper.notifyAppActivity(
                app,
                "Backup Exported",
                "Your SkyWave library backup JSON was saved safely.",
                "backup_export"
            )
        }
    }

    fun importBackupJson(uri: Uri) = viewModelScope.launch {
        backupHelper.importJsonBackupFromUri(app, uri)
            .onSuccess { msg ->
                Toast.makeText(app, msg, Toast.LENGTH_LONG).show()
                com.example.ui.components.SkyWaveNotificationHelper.notifyAppActivity(app, "Backup Restored", msg, "backup_import")
            }
            .onFailure { err -> Toast.makeText(app, err.message ?: "Invalid backup file", Toast.LENGTH_LONG).show() }
    }

    fun importPlaylistFile(uri: Uri) = viewModelScope.launch {
        backupHelper.importPlaylistFromUri(app, uri)
            .onSuccess { msg -> Toast.makeText(app, msg, Toast.LENGTH_LONG).show() }
            .onFailure { err -> Toast.makeText(app, err.message ?: "Playlist import failed", Toast.LENGTH_LONG).show() }
    }

    fun importPlaylistFromUrl(
        url: String,
        onProgress: (current: Int, total: Int, status: String) -> Unit,
        onResult: (Result<String>) -> Unit,
        targetPlaylistId: Long? = null
    ) = viewModelScope.launch {
        val importer = com.example.data.remote.PlaylistImporter(
            innerTubeClient = innerTube,
            dao = dao
        )
        val result = importer.importFromUrl(url, targetPlaylistId = targetPlaylistId) { cur, tot, msg ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                onProgress(cur, tot, msg)
            }
        }
        result
            .onSuccess { msg ->
                Toast.makeText(app, msg, Toast.LENGTH_LONG).show()
                com.example.ui.components.SkyWaveNotificationHelper.notifyAppActivity(
                    app,
                    "Playlist Imported",
                    msg,
                    "playlist_import"
                )
            }
            .onFailure { err -> Toast.makeText(app, err.message ?: "Playlist import failed", Toast.LENGTH_LONG).show() }
        onResult(result)
    }

    fun saveCollectionAsNewPlaylist(
        detail: CollectionDetail,
        customName: String,
        onProgress: (Int, Int, String) -> Unit,
        onDone: (Result<String>) -> Unit
    ) = viewModelScope.launch {
        val importer = com.example.data.remote.PlaylistImporter(innerTube, dao)
        val res = importer.saveCollectionAsNewPlaylist(detail, customName) { cur, tot, msg ->
            viewModelScope.launch(Dispatchers.Main.immediate) { onProgress(cur, tot, msg) }
        }
        res.onSuccess { msg ->
            Toast.makeText(app, msg, Toast.LENGTH_LONG).show()
            com.example.ui.components.SkyWaveNotificationHelper.notifyAppActivity(app, "Playlist Saved", msg, "playlist_save")
        }.onFailure { err ->
            Toast.makeText(app, err.message ?: "Failed to save playlist", Toast.LENGTH_LONG).show()
        }
        onDone(res)
    }

    fun mergeCollectionIntoPlaylists(
        detail: CollectionDetail,
        targetIds: List<Long>,
        onProgress: (Int, Int, String) -> Unit,
        onDone: (Result<String>) -> Unit
    ) = viewModelScope.launch {
        val importer = com.example.data.remote.PlaylistImporter(innerTube, dao)
        val res = importer.mergeTracksIntoPlaylists(detail.tracks, targetIds) { cur, tot, msg ->
            viewModelScope.launch(Dispatchers.Main.immediate) { onProgress(cur, tot, msg) }
        }
        res.onSuccess { msg ->
            Toast.makeText(app, msg, Toast.LENGTH_LONG).show()
        }.onFailure { err ->
            Toast.makeText(app, err.message ?: "Failed to merge playlist", Toast.LENGTH_LONG).show()
        }
        onDone(res)
    }

    fun syncSavedYoutubePlaylist(playlist: PlaylistEntity) = viewModelScope.launch {
        Toast.makeText(app, "Syncing \"${playlist.name}\" from YouTube…", Toast.LENGTH_SHORT).show()
        val importer = com.example.data.remote.PlaylistImporter(innerTube, dao)
        val res = importer.syncYoutubePlaylist(playlist)
        res.onSuccess { msg ->
            Toast.makeText(app, msg, Toast.LENGTH_LONG).show()
        }.onFailure { err ->
            Toast.makeText(app, err.message ?: "Sync failed", Toast.LENGTH_LONG).show()
        }
    }

    fun exportM3u8(uri: Uri) = viewModelScope.launch {
        val m3u = backupHelper.exportM3u8Playlists()
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                app.contentResolver.openOutputStream(uri)?.use { it.write(m3u.toByteArray()) }
            }.isSuccess
        }
        Toast.makeText(app, if (ok) "Playlists exported (.m3u8)" else "Export failed", Toast.LENGTH_SHORT).show()
    }

    fun setLastFm(user: String, enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setLastFm(user, enabled)
        if (!enabled || user.isBlank()) {
            _lastFmStatus.value = IntegrationStatus.UNCONFIGURED
            return@launch
        }
        _lastFmStatus.value = IntegrationStatus.VALIDATING
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url("https://www.last.fm/user/${Uri.encode(user.trim())}").get().build()
                innerTube.okHttpClient.newCall(req).execute().use { it.code in 200..399 }
            }.getOrDefault(false)
        }
        _lastFmStatus.value = if (ok) IntegrationStatus.VERIFIED else IntegrationStatus.REJECTED
    }

    fun setListenBrainz(token: String, enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setListenBrainz(token, enabled)
        if (!enabled || token.isBlank()) {
            _listenBrainzStatus.value = IntegrationStatus.UNCONFIGURED
            return@launch
        }
        _listenBrainzStatus.value = IntegrationStatus.VALIDATING
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("https://api.listenbrainz.org/1/validate-token")
                    .header("Authorization", "Token ${token.trim()}")
                    .get()
                    .build()
                innerTube.okHttpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    resp.isSuccessful && body.contains("\"valid\":true")
                }
            }.getOrDefault(false)
        }
        _listenBrainzStatus.value = if (ok) IntegrationStatus.VERIFIED else IntegrationStatus.REJECTED
    }

    fun testHapticPulse(): Boolean = playerController.hapticsEngine.pulse(preferences.value.hapticStrength, 24L)
    fun hapticsStatusSummary(): String = playerController.hapticsEngine.statusSummary

    // Preference mutators
    fun setThemeMode(m: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(m) }
    fun setAccentPreset(a: AccentPreset) = viewModelScope.launch { prefsRepo.setAccentPreset(a) }
    fun setFontOption(f: AppFontOption) = viewModelScope.launch { prefsRepo.setFontOption(f) }
    fun setNavbarStyle(s: NavbarStyle) = viewModelScope.launch { prefsRepo.setNavbarStyle(s) }
    fun setGlassIntensity(v: Float) = viewModelScope.launch { prefsRepo.setGlassIntensity(v) }
    fun setDynamicArtTint(v: Boolean) = viewModelScope.launch { prefsRepo.setDynamicArtTint(v) }
    fun setSignalPathBanner(v: Boolean) = viewModelScope.launch { prefsRepo.setShowSignalPathBanner(v) }
    fun setCompactCards(v: Boolean) = viewModelScope.launch { prefsRepo.setCompactTrackCards(v) }

    fun setPlayerVisualStyle(s: PlayerVisualStyle) = viewModelScope.launch { prefsRepo.setPlayerVisualStyle(s) }
    fun setMiniPlayerTimelineStyle(s: MiniPlayerTimelineStyle) = viewModelScope.launch { prefsRepo.setMiniPlayerTimelineStyle(s) }
    fun setMiniPlayerSwipeSkip(v: Boolean) = viewModelScope.launch { prefsRepo.setMiniPlayerSwipeSkip(v) }
    fun setMiniPlayerSwipeDismiss(v: Boolean) = viewModelScope.launch { prefsRepo.setMiniPlayerSwipeDismiss(v) }
    fun setCanvasArtworkLoop(v: Boolean) = viewModelScope.launch { prefsRepo.setCanvasArtworkLoop(v) }
    fun setKeepScreenOnPlayer(v: Boolean) = viewModelScope.launch { prefsRepo.setKeepScreenOnPlayer(v) }
    fun setPauseOnHeadsetDisconnect(v: Boolean) = viewModelScope.launch { prefsRepo.setPauseOnHeadsetDisconnect(v) }

    fun setAudioQuality(q: AudioQuality) = viewModelScope.launch { prefsRepo.setAudioQuality(q) }
    fun setVideoQuality(q: VideoQuality) = viewModelScope.launch {
        prefsRepo.setVideoQuality(q)
        playerController.applyVideoQuality(q)
    }
    fun setStreamPriority(p: StreamSourcePriority) = viewModelScope.launch { prefsRepo.setStreamSourcePriority(p) }
    fun setBitPerfect(v: Boolean) = viewModelScope.launch { prefsRepo.setBitPerfect(v) }
    fun setDacDriver(d: DacDriverMode) = viewModelScope.launch { prefsRepo.setDacDriver(d) }
    fun setBufferPreset(b: BufferPreset) = viewModelScope.launch { prefsRepo.setBufferPreset(b) }
    fun setCrossfadeSeconds(s: Int) = viewModelScope.launch { prefsRepo.setCrossfadeSeconds(s) }
    fun setGapless(e: Boolean) = viewModelScope.launch { prefsRepo.setGapless(e) }
    fun setNormalize(e: Boolean) = viewModelScope.launch { prefsRepo.setNormalize(e) }
    fun setSkipSilence(e: Boolean) = viewModelScope.launch { prefsRepo.setSkipSilence(e) }
    fun setStopOnTaskClear(e: Boolean) = viewModelScope.launch { prefsRepo.setStopOnTaskClear(e) }
    fun setPlaybackPitch(p: Float) = viewModelScope.launch { prefsRepo.setPlaybackPitch(p) }

    fun setLyricsProvider(m: LyricsProviderMode) = viewModelScope.launch { prefsRepo.setLyricsProvider(m) }
    fun setLyricsAnimationStyle(s: LyricsAnimationStyle) = viewModelScope.launch { prefsRepo.setLyricsAnimationStyle(s) }
    fun setKaraokeWordSync(v: Boolean) = viewModelScope.launch { prefsRepo.setKaraokeWordSync(v) }
    fun setAutoSaveLyrics(e: Boolean) = viewModelScope.launch { prefsRepo.setAutoSaveLyrics(e) }
    fun setShowRomanization(e: Boolean) = viewModelScope.launch { prefsRepo.setShowRomanization(e) }
    fun setShowTranslation(e: Boolean) = viewModelScope.launch { prefsRepo.setShowTranslation(e) }
    fun setBlurLyrics(e: Boolean) = viewModelScope.launch { prefsRepo.setBlurInactiveLyrics(e) }
    fun setContributeLyrics(e: Boolean) = viewModelScope.launch { prefsRepo.setContributeLyrics(e) }
    fun setLyricOffsetMs(ms: Long) = viewModelScope.launch { prefsRepo.setLyricOffsetMs(ms) }
    fun setLyricFontScale(sc: Float) = viewModelScope.launch { prefsRepo.setLyricFontScale(sc) }

    fun setMusicHaptics(e: Boolean) = viewModelScope.launch { prefsRepo.setMusicHaptics(e) }
    fun setUiHaptics(e: Boolean) = viewModelScope.launch { prefsRepo.setUiHaptics(e) }
    fun setHapticStrength(s: HapticStrength) = viewModelScope.launch { prefsRepo.setHapticStrength(s) }

    fun setEqEnabled(e: Boolean) = viewModelScope.launch { prefsRepo.setEqEnabled(e) }
    fun setEqBandMode(mode: com.example.model.EqBandMode) = viewModelScope.launch { prefsRepo.setEqBandMode(mode) }
    fun applyEqPreset(preset: EqPreset) = viewModelScope.launch { prefsRepo.applyEqPreset(preset) }
    fun saveCustomEqPreset(name: String) = viewModelScope.launch {
        val p = preferences.value
        prefsRepo.saveCustomEqPreset(name, p.eqBands15, p.bassBoost, p.virtualizer)
    }
    fun deleteCustomEqPreset(id: String) = viewModelScope.launch { prefsRepo.deleteCustomEqPreset(id) }
    fun setEqBand(idx: Int, db: Float) = viewModelScope.launch { prefsRepo.setEqBand(idx, db, preferences.value.eqBands15) }
    fun setBassBoost(v: Float) = viewModelScope.launch { prefsRepo.setBassBoost(v) }
    fun setTrebleBoost(v: Float) = viewModelScope.launch { prefsRepo.setTrebleBoost(v) }
    fun setStereoBalance(v: Float) = viewModelScope.launch { prefsRepo.setStereoBalance(v) }
    fun setVirtualizer(v: Float) = viewModelScope.launch { prefsRepo.setVirtualizer(v) }
    fun setLoudnessBoost(v: Float) = viewModelScope.launch { prefsRepo.setLoudnessBoost(v) }

    fun setCustomAddonUrl(url: String) = viewModelScope.launch { prefsRepo.setCustomAddonUrl(url) }
    fun setDiscordRpc(enabled: Boolean) = viewModelScope.launch { prefsRepo.setDiscordRpc(enabled) }

    fun setWavyNotification(e: Boolean) = viewModelScope.launch { prefsRepo.setWavyNotification(e) }
    fun setLocalOnlyPrivacy(e: Boolean) = viewModelScope.launch { prefsRepo.setLocalOnlyPrivacy(e) }
    fun setDisableDiagnosticLogs(e: Boolean) = viewModelScope.launch { prefsRepo.setDisableDiagnosticLogs(e) }

    fun setOriginIslandEnabled(e: Boolean) = viewModelScope.launch { prefsRepo.setOriginIslandEnabled(e) }
    fun setOriginIslandShowWaveform(e: Boolean) = viewModelScope.launch { prefsRepo.setOriginIslandShowWaveform(e) }
    fun setOnboardingPermissionsCompleted(done: Boolean) = viewModelScope.launch { prefsRepo.setOnboardingPermissionsCompleted(done) }

    fun setGpuBlur(e: Boolean) = viewModelScope.launch { prefsRepo.setGpuBlur(e) }
    fun setEarlyLyricsAnimations(e: Boolean) = viewModelScope.launch { prefsRepo.setEarlyLyricsAnimations(e) }
    fun setInfiniteRadioRefill(e: Boolean) = viewModelScope.launch { prefsRepo.setInfiniteRadioRefill(e) }
    fun setAggressivePrecache(e: Boolean) = viewModelScope.launch { prefsRepo.setAggressivePrecache(e) }

    fun setLiveBgEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setLiveBgEnabled(v) }
    fun setLiveBgThemeId(id: String) = viewModelScope.launch { prefsRepo.setLiveBgThemeId(id) }
    fun setLiveBgOpacity(v: Float) = viewModelScope.launch { prefsRepo.setLiveBgOpacity(v) }

    fun setProfile(name: String, handle: String, badge: String, avatarUri: String) =
        viewModelScope.launch {
            val persistedAvatar = withContext(Dispatchers.IO) {
                val trimmed = avatarUri.trim()
                if (trimmed.isBlank()) return@withContext ""
                // Already copied to internal storage? Keep it as-is!
                if (trimmed.startsWith("file://") && trimmed.contains(app.filesDir.absolutePath)) {
                    return@withContext trimmed
                }
                runCatching {
                    val uri = Uri.parse(trimmed)
                    val dir = java.io.File(app.filesDir, "profile_avatars").apply { mkdirs() }
                    dir.listFiles()?.forEach { it.delete() }
                    val dest = java.io.File(dir, "avatar_${System.currentTimeMillis()}.jpg")
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (dest.exists() && dest.length() > 0L) Uri.fromFile(dest).toString() else trimmed
                }.getOrDefault(trimmed)
            }
            prefsRepo.setProfile(name, handle, badge, persistedAvatar)
        }
    fun setSkippedUpdateVersionCode(code: Int) =
        viewModelScope.launch { prefsRepo.setSkippedUpdateVersionCode(code) }

    fun setAppLanguage(lang: AppLanguage) = viewModelScope.launch { prefsRepo.setAppLanguage(lang) }

    fun switchPlaybackMode(mode: PlaybackMode) = playerController.switchPlaybackMode(mode)

    suspend fun runAutoSelfHeal(): List<String> = playerController.runAutoSelfHeal(innerTube)

    class Factory(private val app: SkyWaveApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SkyWaveViewModel(app) as T
    }
}
