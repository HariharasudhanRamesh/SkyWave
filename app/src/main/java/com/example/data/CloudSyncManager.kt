package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.data.local.AuthRepository
import com.example.data.local.AuthState
import com.example.data.local.HistoryTrackEntity
import com.example.data.local.LikedTrackEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.RecentSearchEntity
import com.example.data.local.SkyWaveDao
import com.example.data.remote.SupabaseClient
import com.example.model.AccentPreset
import com.example.model.AppFontOption
import com.example.model.AppLanguage
import com.example.model.AudioQuality
import com.example.model.EqBandMode
import com.example.model.EqPreset
import com.example.model.EqPresetCodec
import com.example.model.LyricsAnimationStyle
import com.example.model.LyricsProviderMode
import com.example.model.NavbarStyle
import com.example.model.PlayerPreferences
import com.example.model.ThemeMode
import com.example.model.VideoQuality
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import kotlin.math.max

data class CloudSyncStatus(
    val isSignedIn: Boolean = false,
    val email: String = "",
    val isSyncing: Boolean = false,
    val lastSyncedAtMs: Long = 0L,
    val lastRestoreAtMs: Long = 0L,
    val statusMessage: String = "Sign in to enable automatic cloud backup",
    val lastError: String? = null,
    val likedCount: Int = 0,
    val playlistsCount: Int = 0,
    val historyCount: Int = 0,
    val recentSearchesCount: Int = 0
)

/**
 * Automatic & manual cross-device Supabase Cloud Backup / Restore manager.
 *
 * When a user signs in with their Gmail/email account:
 *  - Every liked song, playlist (+ tracks including YouTube/Spotify imports), listening history,
 *    play counts, recent searches, profile details + avatar photo, and core EQ/app preferences
 *    are automatically synced to `public.skywave_cloud_backups` (RLS-protected by user_id).
 *  - After uninstall/reinstall or on a brand-new phone, signing in with the same account
 *    automatically restores and smart-merges everything without losing local items.
 */
class CloudSyncManager(
    private val context: Context,
    private val supabaseClient: SupabaseClient,
    private val authRepository: AuthRepository,
    private val dao: SkyWaveDao,
    private val prefsRepo: PreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private val _status = MutableStateFlow(CloudSyncStatus())
    val status: StateFlow<CloudSyncStatus> = _status.asStateFlow()

    @Volatile
    private var isRestoring = false

    @Volatile
    private var lastSyncedUserId: String = ""

    @Volatile
    private var lastUploadedHash: String = ""

    private var watchJob: Job? = null
    private var authJob: Job? = null

    fun start() {
        if (authJob != null) return
        authJob = scope.launch {
            authRepository.authState
                .distinctUntilChanged { a, b -> a.userId == b.userId && a.isSignedIn == b.isSignedIn && a.email == b.email }
                .collect { state ->
                    if (state.isSignedIn) {
                        _status.update {
                            it.copy(
                                isSignedIn = true,
                                email = state.email,
                                statusMessage = "Cloud backup active for ${state.email.ifBlank { "account" }}",
                                lastError = null
                            )
                        }
                        if (lastSyncedUserId != state.userId) {
                            lastSyncedUserId = state.userId
                            lastUploadedHash = ""
                            // Restore existing cloud data first (smart merge), then ensure current state is backed up!
                            restoreNow(silent = true)
                            backupNow(force = false)
                        }
                        startAutoBackupWatcher()
                    } else {
                        lastSyncedUserId = ""
                        lastUploadedHash = ""
                        watchJob?.cancel()
                        watchJob = null
                        _status.value = CloudSyncStatus(
                            isSignedIn = false,
                            statusMessage = "Sign in to enable automatic cloud backup"
                        )
                    }
                }
        }
    }

    @OptIn(FlowPreview::class)
    private fun startAutoBackupWatcher() {
        watchJob?.cancel()
        watchJob = scope.launch {
            val triggerFlow = combine(
                dao.observeLikedIds(),
                dao.observePlaylists(),
                dao.observeAllPlaylistTracksCount(),
                dao.observeHistory(),
                dao.observeRecentSearches()
            ) { liked, pls, plTrackCount, hist, recents ->
                "${liked.size}:${pls.size}:$plTrackCount:${hist.size}:${hist.sumOf { it.playCount }}:${recents.size}"
            }.combine(prefsRepo.preferences) { dbSig, p ->
                "$dbSig|${p.profileName}|${p.profileHandle}|${p.profileBadge}|${p.profileAvatarUri}|${p.themeMode}|${p.accentPreset}|${p.liveBgThemeId}|${p.eqPresetSignature()}|${p.appLanguage}|${p.audioQuality}|${p.videoQuality}"
            }
            triggerFlow
                .distinctUntilChanged()
                .debounce(3000L)
                .collect {
                    if (!isRestoring) {
                        backupNow(force = false)
                    }
                }
        }
    }

    suspend fun backupNow(force: Boolean = true): Result<String> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            if (isRestoring && !force) return@withLock Result.success("Skipped while restoring")
            val auth = ensureValidAuthSession().getOrElse {
                _status.update { s -> s.copy(isSyncing = false, lastError = it.localizedMessage) }
                return@withLock Result.failure(it)
            }
            _status.update { it.copy(isSyncing = true, statusMessage = "Backing up to SkyWave Cloud…", lastError = null) }
            runCatching {
                val liked = dao.getAllLikedSnapshot()
                val history = dao.getAllHistorySnapshot()
                val playlists = dao.getAllPlaylistsSnapshot()
                val tracksByPlaylist = playlists.associate { pl -> pl.id to dao.getPlaylistTracksSnapshot(pl.id) }
                val recents = dao.getAllRecentSearchesSnapshot()
                val prefs = prefsRepo.preferences.first()

                val avatarDataUrl = encodeAvatarForCloud(prefs.profileAvatarUri)
                val payloadJson = buildPayloadJson(
                    liked = liked,
                    history = history,
                    playlists = playlists,
                    tracksByPlaylist = tracksByPlaylist,
                    recentSearches = recents,
                    prefs = prefs
                )
                val payloadHash = computePayloadHash(payloadJson, avatarDataUrl)
                if (!force && payloadHash == lastUploadedHash && lastUploadedHash.isNotEmpty()) {
                    _status.update {
                        it.copy(
                            isSyncing = false,
                            likedCount = liked.size,
                            playlistsCount = playlists.size,
                            historyCount = history.size,
                            recentSearchesCount = recents.size,
                            statusMessage = "Everything is up to date in cloud"
                        )
                    }
                    return@runCatching "Already up to date"
                }

                // Upload with automatic JWT refresh retry if expired (HTTP 401/403)
                var uploadRes = supabaseClient.upsertCloudBackup(
                    accessToken = auth.accessToken,
                    userId = auth.userId,
                    email = auth.email,
                    payloadJson = payloadJson,
                    avatarDataUrl = avatarDataUrl,
                    likedCount = liked.size,
                    playlistsCount = playlists.size,
                    historyCount = history.size,
                    recentSearchesCount = recents.size,
                    appVersion = BuildConfig.VERSION_NAME
                )
                if (uploadRes.isFailure && isUnauthorizedError(uploadRes.exceptionOrNull())) {
                    val refreshed = refreshAndSaveSession(auth).getOrThrow()
                    uploadRes = supabaseClient.upsertCloudBackup(
                        accessToken = refreshed.accessToken,
                        userId = refreshed.userId,
                        email = refreshed.email,
                        payloadJson = payloadJson,
                        avatarDataUrl = avatarDataUrl,
                        likedCount = liked.size,
                        playlistsCount = playlists.size,
                        historyCount = history.size,
                        recentSearchesCount = recents.size,
                        appVersion = BuildConfig.VERSION_NAME
                    )
                }
                uploadRes.getOrThrow()
                lastUploadedHash = payloadHash
                val now = System.currentTimeMillis()
                val msg = "Backed up ${liked.size} liked, ${playlists.size} playlists, ${history.size} history"
                _status.update {
                    it.copy(
                        isSignedIn = true,
                        email = auth.email,
                        isSyncing = false,
                        lastSyncedAtMs = now,
                        statusMessage = msg,
                        lastError = null,
                        likedCount = liked.size,
                        playlistsCount = playlists.size,
                        historyCount = history.size,
                        recentSearchesCount = recents.size
                    )
                }
                msg
            }.onFailure { err ->
                Log.w(TAG, "Cloud backup failed: ${err.message}")
                _status.update {
                    it.copy(
                        isSyncing = false,
                        statusMessage = "Cloud backup paused — will retry automatically",
                        lastError = err.localizedMessage
                    )
                }
            }
        }
    }

    suspend fun restoreNow(silent: Boolean = false): Result<String> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val auth = ensureValidAuthSession().getOrElse {
                if (!silent) _status.update { s -> s.copy(isSyncing = false, lastError = it.localizedMessage) }
                return@withLock Result.failure(it)
            }
            isRestoring = true
            _status.update { it.copy(isSyncing = true, statusMessage = "Restoring from SkyWave Cloud…", lastError = null) }
            try {
                var fetchRes = supabaseClient.fetchCloudBackup(auth.accessToken, auth.userId)
                if (fetchRes.isFailure && isUnauthorizedError(fetchRes.exceptionOrNull())) {
                    val refreshed = refreshAndSaveSession(auth).getOrThrow()
                    fetchRes = supabaseClient.fetchCloudBackup(refreshed.accessToken, refreshed.userId)
                }
                val cloud = fetchRes.getOrThrow()
                if (cloud == null) {
                    val msg = "No previous cloud backup found — your data will auto-backup now"
                    _status.update { it.copy(isSyncing = false, statusMessage = msg, lastError = null) }
                    return@withLock Result.success(msg)
                }

                val root = JSONObject(cloud.payloadJson)
                var mergedLiked = 0
                var mergedHistory = 0
                var mergedPlaylists = 0
                var mergedRecents = 0

                // 1. Merge Liked tracks (keep latest likedAt)
                val existingLikedMap = dao.getAllLikedSnapshot().associateBy { it.id }
                root.optJSONArray("liked")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id").ifBlank { continue }
                        val cloudLikedAt = o.optLong("likedAt", System.currentTimeMillis())
                        val local = existingLikedMap[id]
                        if (local == null || cloudLikedAt > local.likedAt) {
                            dao.upsertLiked(
                                LikedTrackEntity(
                                    id = id,
                                    title = o.optString("title"),
                                    artist = o.optString("artist"),
                                    album = o.optString("album"),
                                    thumbnailUrl = o.optString("thumbnailUrl"),
                                    durationSec = o.optLong("durationSec", 0L),
                                    isVideo = o.optBoolean("isVideo", false),
                                    likedAt = cloudLikedAt
                                )
                            )
                            mergedLiked++
                        }
                    }
                }

                // 2. Merge History (keep max playCount & latest playedAt)
                val existingHistoryMap = dao.getAllHistorySnapshot().associateBy { it.id }
                root.optJSONArray("history")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id").ifBlank { continue }
                        val cloudPlays = o.optInt("playCount", 1)
                        val cloudPlayedAt = o.optLong("playedAt", System.currentTimeMillis())
                        val local = existingHistoryMap[id]
                        val targetPlays = mergeHistoryPlayCount(local?.playCount ?: 0, cloudPlays)
                        val targetPlayedAt = max(local?.playedAt ?: 0L, cloudPlayedAt)
                        if (local == null || targetPlays > local.playCount || targetPlayedAt > local.playedAt) {
                            dao.upsertHistory(
                                HistoryTrackEntity(
                                    id = id,
                                    title = o.optString("title").ifBlank { local?.title.orEmpty() },
                                    artist = o.optString("artist").ifBlank { local?.artist.orEmpty() },
                                    album = o.optString("album").ifBlank { local?.album.orEmpty() },
                                    thumbnailUrl = o.optString("thumbnailUrl").ifBlank { local?.thumbnailUrl.orEmpty() },
                                    durationSec = max(local?.durationSec ?: 0L, o.optLong("durationSec", 0L)),
                                    isVideo = o.optBoolean("isVideo", local?.isVideo ?: false),
                                    playCount = targetPlays,
                                    playedAt = targetPlayedAt
                                )
                            )
                            mergedHistory++
                        }
                    }
                }

                // 3. Merge Playlists + Tracks (deduplicate by sourceYoutubePlaylistId or lowercase name!)
                val existingPlaylists = dao.getAllPlaylistsSnapshot().toMutableList()
                val plByKey = existingPlaylists.associateBy { normalizePlaylistKey(it.name, it.sourceYoutubePlaylistId) }.toMutableMap()
                root.optJSONArray("playlists")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val name = o.optString("name", "Restored Playlist").ifBlank { "Restored Playlist" }
                        val desc = o.optString("description")
                        val srcYt = o.optString("sourceYoutubePlaylistId").takeIf { it.isNotBlank() }
                        val coverUrl = o.optString("coverUrl")
                        val key = normalizePlaylistKey(name, srcYt)
                        val targetId = plByKey[key]?.id ?: dao.insertPlaylist(
                            PlaylistEntity(
                                name = name,
                                description = desc,
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                sourceYoutubePlaylistId = srcYt,
                                coverUrl = coverUrl
                            )
                        ).also { newId ->
                            val entity = PlaylistEntity(
                                id = newId,
                                name = name,
                                description = desc,
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                sourceYoutubePlaylistId = srcYt,
                                coverUrl = coverUrl
                            )
                            plByKey[key] = entity
                        }

                        val existingTrackIds = dao.getPlaylistTrackIds(targetId).toHashSet()
                        val tracksArr = o.optJSONArray("tracks") ?: JSONArray()
                        for (j in 0 until tracksArr.length()) {
                            val t = tracksArr.optJSONObject(j) ?: continue
                            val trackId = t.optString("trackId").ifBlank { continue }
                            if (trackId !in existingTrackIds) {
                                dao.insertPlaylistTrack(
                                    PlaylistTrackEntity(
                                        playlistId = targetId,
                                        trackId = trackId,
                                        title = t.optString("title"),
                                        artist = t.optString("artist"),
                                        album = t.optString("album"),
                                        thumbnailUrl = t.optString("thumbnailUrl"),
                                        durationSec = t.optLong("durationSec", 0L),
                                        isVideo = t.optBoolean("isVideo", false),
                                        addedAt = t.optLong("addedAt", System.currentTimeMillis())
                                    )
                                )
                                existingTrackIds.add(trackId)
                            }
                        }
                        mergedPlaylists++
                    }
                }

                // 4. Merge Recent Searches
                root.optJSONArray("recentSearches")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val q = o.optString("query").trim().ifBlank { continue }
                        dao.upsertRecentSearch(
                            RecentSearchEntity(
                                query = q,
                                searchedAt = o.optLong("searchedAt", System.currentTimeMillis())
                            )
                        )
                        mergedRecents++
                    }
                }

                // 5. Restore Profile + Avatar image (writes base64 JPEG back to filesDir/avatars/)
                val currentPrefs = prefsRepo.preferences.first()
                val profileObj = root.optJSONObject("profile")
                val restoredAvatarUri = restoreAvatarFromCloud(cloud.avatarDataUrl)
                    ?.takeIf { it.isNotBlank() }
                    ?: currentPrefs.profileAvatarUri
                if (profileObj != null || restoredAvatarUri != currentPrefs.profileAvatarUri) {
                    val pName = profileObj?.optString("name")?.takeIf { it.isNotBlank() } ?: currentPrefs.profileName
                    val pHandle = profileObj?.optString("handle")?.takeIf { it.isNotBlank() } ?: currentPrefs.profileHandle
                    val pBadge = profileObj?.optString("badge")?.takeIf { it.isNotBlank() } ?: currentPrefs.profileBadge
                    prefsRepo.setProfile(pName, pHandle, pBadge, restoredAvatarUri)
                }

                // 6. Restore Preferences / EQ / Theme / Language
                root.optJSONObject("preferences")?.let { p ->
                    applyRestoredPreferences(p)
                }

                val now = System.currentTimeMillis()
                val totalLiked = dao.getAllLikedSnapshot().size
                val totalPlaylists = dao.getAllPlaylistsSnapshot().size
                val totalHistory = dao.getAllHistorySnapshot().size
                val totalRecents = dao.getAllRecentSearchesSnapshot().size
                lastUploadedHash = computePayloadHash(cloud.payloadJson, cloud.avatarDataUrl)
                val msg = "Restored: $totalLiked liked, $totalPlaylists playlists, $totalHistory history"
                if (silent && (mergedLiked > 0 || mergedPlaylists > 0 || mergedHistory > 0 || mergedRecents > 0)) {
                    withContext(Dispatchers.Main) {
                        runCatching {
                            android.widget.Toast.makeText(
                                context,
                                "Cloud backup restored ($totalLiked liked, $totalPlaylists playlists)",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
                _status.update {
                    it.copy(
                        isSignedIn = true,
                        email = auth.email,
                        isSyncing = false,
                        lastRestoreAtMs = now,
                        statusMessage = msg,
                        lastError = null,
                        likedCount = totalLiked,
                        playlistsCount = totalPlaylists,
                        historyCount = totalHistory,
                        recentSearchesCount = totalRecents
                    )
                }
                Result.success(msg)
            } catch (e: Exception) {
                Log.w(TAG, "Cloud restore failed: ${e.message}")
                _status.update {
                    it.copy(
                        isSyncing = false,
                        statusMessage = if (silent) "Could not restore cloud backup yet" else "Restore failed",
                        lastError = e.localizedMessage
                    )
                }
                Result.failure(e)
            } finally {
                isRestoring = false
            }
        }
    }

    private suspend fun applyRestoredPreferences(p: JSONObject) {
        p.optString("themeMode").takeIf { it.isNotBlank() }?.let { v ->
            runCatching { prefsRepo.setThemeMode(ThemeMode.valueOf(v)) }
        }
        p.optString("accentPreset").takeIf { it.isNotBlank() }?.let { v ->
            runCatching { prefsRepo.setAccentPreset(AccentPreset.valueOf(v)) }
        }
        p.optString("fontOption").takeIf { it.isNotBlank() }?.let { id ->
            AppFontOption.entries.firstOrNull { it.id == id }?.let { prefsRepo.setFontOption(it) }
        }
        p.optString("navbarStyle").takeIf { it.isNotBlank() }?.let { v ->
            runCatching { prefsRepo.setNavbarStyle(NavbarStyle.valueOf(v)) }
        }
        if (p.has("glassIntensity")) prefsRepo.setGlassIntensity(p.optDouble("glassIntensity", 0.72).toFloat())
        if (p.has("liveBgEnabled")) prefsRepo.setLiveBgEnabled(p.optBoolean("liveBgEnabled", true))
        p.optString("liveBgThemeId").takeIf { it.isNotBlank() }?.let { prefsRepo.setLiveBgThemeId(it) }
        if (p.has("liveBgOpacity")) prefsRepo.setLiveBgOpacity(p.optDouble("liveBgOpacity", 0.65).toFloat())
        p.optString("audioQuality").takeIf { it.isNotBlank() }?.let { v ->
            runCatching { prefsRepo.setAudioQuality(AudioQuality.valueOf(v)) }
        }
        p.optString("videoQuality").takeIf { it.isNotBlank() }?.let { v ->
            runCatching { prefsRepo.setVideoQuality(VideoQuality.valueOf(v)) }
        }
        if (p.has("crossfadeSeconds")) prefsRepo.setCrossfadeSeconds(p.optInt("crossfadeSeconds", 4))
        if (p.has("gaplessPlayback")) prefsRepo.setGapless(p.optBoolean("gaplessPlayback", true))
        if (p.has("normalizeVolume")) prefsRepo.setNormalize(p.optBoolean("normalizeVolume", true))
        if (p.has("skipSilence")) prefsRepo.setSkipSilence(p.optBoolean("skipSilence", false))
        if (p.has("originIslandEnabled")) prefsRepo.setOriginIslandEnabled(p.optBoolean("originIslandEnabled", true))
        p.optString("lyricsProviderMode").takeIf { it.isNotBlank() }?.let { v ->
            runCatching { prefsRepo.setLyricsProvider(LyricsProviderMode.valueOf(v)) }
        }
        p.optString("lyricsAnimationStyle").takeIf { it.isNotBlank() }?.let { v ->
            runCatching { prefsRepo.setLyricsAnimationStyle(LyricsAnimationStyle.valueOf(v)) }
        }
        p.optString("appLanguage").takeIf { it.isNotBlank() }?.let { v ->
            runCatching { prefsRepo.setAppLanguage(AppLanguage.valueOf(v)) }
        }
        if (p.has("eqEnabled")) prefsRepo.setEqEnabled(p.optBoolean("eqEnabled", false))
        p.optString("eqBandMode").takeIf { it.isNotBlank() }?.let { v ->
            runCatching { prefsRepo.setEqBandMode(EqBandMode.valueOf(v)) }
        }
        if (p.has("bassBoost")) prefsRepo.setBassBoost(p.optDouble("bassBoost", 0.15).toFloat())
        if (p.has("trebleBoost")) prefsRepo.setTrebleBoost(p.optDouble("trebleBoost", 0.0).toFloat())
        if (p.has("stereoBalance")) prefsRepo.setStereoBalance(p.optDouble("stereoBalance", 0.0).toFloat())
        if (p.has("virtualizer")) prefsRepo.setVirtualizer(p.optDouble("virtualizer", 0.25).toFloat())
        if (p.has("loudnessBoost")) prefsRepo.setLoudnessBoost(p.optDouble("loudnessBoost", 0.25).toFloat())
        p.optJSONArray("eqBands15")?.let { arr ->
            if (arr.length() == 15) {
                val restoredBands = (0 until 15).map { arr.optDouble(it, 0.0).toFloat() }
                val eqId = p.optString("activeEqPresetId", "custom")
                prefsRepo.applyEqPreset(
                    EqPreset(
                        id = eqId,
                        name = eqId,
                        category = "Restored",
                        bands15 = restoredBands,
                        bassBoost = p.optDouble("bassBoost", 0.15).toFloat(),
                        virtualizer = p.optDouble("virtualizer", 0.25).toFloat()
                    )
                )
                if (!p.optBoolean("eqEnabled", false)) prefsRepo.setEqEnabled(false)
            }
        }
    }

    private suspend fun ensureValidAuthSession(): Result<AuthState> {
        val state = authRepository.authState.first()
        if (!state.isSignedIn) {
            return Result.failure(IllegalStateException("Not signed in"))
        }
        return Result.success(state)
    }

    private suspend fun refreshAndSaveSession(oldState: AuthState): Result<AuthState> {
        if (oldState.refreshToken.isBlank()) {
            return Result.failure(IllegalStateException("Session expired — please sign in again"))
        }
        val newSession = supabaseClient.refreshAuthSession(oldState.refreshToken).getOrElse {
            return Result.failure(it)
        }
        authRepository.saveSession(newSession)
        return Result.success(
            AuthState(
                accessToken = newSession.accessToken,
                refreshToken = newSession.refreshToken,
                userId = newSession.userId,
                email = newSession.email
            )
        )
    }

    private fun encodeAvatarForCloud(avatarUri: String): String? {
        if (avatarUri.isBlank()) return null
        if (avatarUri.startsWith("https://")) return avatarUri
        if (avatarUri.startsWith("data:image/")) return avatarUri.takeIf { it.length <= MAX_AVATAR_DATA_URL_CHARS }
        return runCatching {
            val uri = Uri.parse(avatarUri)
            val rawBytes = when (uri.scheme) {
                "content" -> context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                "file" -> uri.path?.let { File(it).takeIf(File::exists)?.readBytes() }
                else -> File(avatarUri).takeIf(File::exists)?.readBytes()
            } ?: return null
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
            val maxDim = 256
            val scale = minOf(1f, maxDim.toFloat() / maxOf(decoded.width, decoded.height).toFloat())
            val w = (decoded.width * scale).toInt().coerceAtLeast(1)
            val h = (decoded.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (w != decoded.width || h != decoded.height) {
                Bitmap.createScaledBitmap(decoded, w, h, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else decoded
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 74, out)
            scaled.recycle()
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            val dataUrl = "data:image/jpeg;base64,$b64"
            dataUrl.takeIf { it.length <= MAX_AVATAR_DATA_URL_CHARS }
        }.onFailure {
            Log.w(TAG, "Avatar encode skipped: ${it.message}")
        }.getOrNull()
    }

    private fun restoreAvatarFromCloud(avatarDataUrl: String?): String? {
        if (avatarDataUrl.isNullOrBlank()) return null
        if (avatarDataUrl.startsWith("https://")) return avatarDataUrl
        if (!avatarDataUrl.startsWith("data:image/")) return null
        val b64 = avatarDataUrl.substringAfter(",", "").ifBlank { return null }
        return runCatching {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            if (bytes.isEmpty() || bytes.size > 200_000) return null
            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            val file = File(dir, "profile_avatar.jpg")
            file.writeBytes(bytes)
            file.toURI().toString()
        }.onFailure {
            Log.w(TAG, "Avatar restore skipped: ${it.message}")
        }.getOrNull()
    }

    private fun PlayerPreferences.eqPresetSignature(): String =
        "$eqEnabled:$eqBandMode:$activeEqPresetId:${eqBands15.joinToString(",")}:$bassBoost:$trebleBoost:$stereoBalance:$virtualizer:$loudnessBoost"

    companion object {
        private const val TAG = "SkyWaveCloudSync"
        private const val MAX_AVATAR_DATA_URL_CHARS = 120_000 // ~90 KB JPEG max

        fun normalizePlaylistKey(name: String, sourceYoutubePlaylistId: String?): String {
            val src = sourceYoutubePlaylistId?.trim().orEmpty()
            return if (src.isNotEmpty()) "src:$src" else "name:${name.trim().lowercase()}"
        }

        fun mergeHistoryPlayCount(localCount: Int, cloudCount: Int): Int =
            maxOf(localCount.coerceAtLeast(0), cloudCount.coerceAtLeast(0))

        fun computePayloadHash(payloadJson: String, avatarDataUrl: String?): String {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(payloadJson.toByteArray(Charsets.UTF_8))
            if (!avatarDataUrl.isNullOrBlank()) {
                digest.update(avatarDataUrl.toByteArray(Charsets.UTF_8))
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }

        fun isUnauthorizedError(error: Throwable?): Boolean {
            val msg = error?.message.orEmpty()
            return msg.contains("HTTP 401") || msg.contains("HTTP 403") || msg.contains("JWT", ignoreCase = true)
        }

        fun buildPayloadJson(
            liked: List<LikedTrackEntity>,
            history: List<HistoryTrackEntity>,
            playlists: List<PlaylistEntity>,
            tracksByPlaylist: Map<Long, List<PlaylistTrackEntity>>,
            recentSearches: List<RecentSearchEntity>,
            prefs: PlayerPreferences
        ): String {
            val root = JSONObject()
            root.put("schema", 1)
            root.put("app", "SkyWave")

            val likedArr = JSONArray()
            liked.forEach { t ->
                likedArr.put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("artist", t.artist)
                    put("album", t.album)
                    put("thumbnailUrl", t.thumbnailUrl)
                    put("durationSec", t.durationSec)
                    put("isVideo", t.isVideo)
                    put("likedAt", t.likedAt)
                })
            }
            root.put("liked", likedArr)

            val histArr = JSONArray()
            history.forEach { h ->
                histArr.put(JSONObject().apply {
                    put("id", h.id)
                    put("title", h.title)
                    put("artist", h.artist)
                    put("album", h.album)
                    put("thumbnailUrl", h.thumbnailUrl)
                    put("durationSec", h.durationSec)
                    put("isVideo", h.isVideo)
                    put("playCount", h.playCount)
                    put("playedAt", h.playedAt)
                })
            }
            root.put("history", histArr)

            val plArr = JSONArray()
            playlists.forEach { pl ->
                val tracksArr = JSONArray()
                tracksByPlaylist[pl.id].orEmpty().forEach { pt ->
                    tracksArr.put(JSONObject().apply {
                        put("trackId", pt.trackId)
                        put("title", pt.title)
                        put("artist", pt.artist)
                        put("album", pt.album)
                        put("thumbnailUrl", pt.thumbnailUrl)
                        put("durationSec", pt.durationSec)
                        put("isVideo", pt.isVideo)
                        put("addedAt", pt.addedAt)
                    })
                }
                plArr.put(JSONObject().apply {
                    put("name", pl.name)
                    put("description", pl.description)
                    put("createdAt", pl.createdAt)
                    put("sourceYoutubePlaylistId", pl.sourceYoutubePlaylistId.orEmpty())
                    put("coverUrl", pl.coverUrl)
                    put("tracks", tracksArr)
                })
            }
            root.put("playlists", plArr)

            val recentsArr = JSONArray()
            recentSearches.forEach { r ->
                recentsArr.put(JSONObject().apply {
                    put("query", r.query)
                    put("searchedAt", r.searchedAt)
                })
            }
            root.put("recentSearches", recentsArr)

            root.put("profile", JSONObject().apply {
                put("name", prefs.profileName)
                put("handle", prefs.profileHandle)
                put("badge", prefs.profileBadge)
            })

            val bandsArr = JSONArray()
            prefs.eqBands15.forEach { bandsArr.put(it.toDouble()) }
            root.put("preferences", JSONObject().apply {
                put("themeMode", prefs.themeMode.name)
                put("accentPreset", prefs.accentPreset.name)
                put("fontOption", prefs.fontOption.id)
                put("navbarStyle", prefs.navbarStyle.name)
                put("glassIntensity", prefs.glassIntensity.toDouble())
                put("liveBgEnabled", prefs.liveBgEnabled)
                put("liveBgThemeId", prefs.liveBgThemeId)
                put("liveBgOpacity", prefs.liveBgOpacity.toDouble())
                put("audioQuality", prefs.audioQuality.name)
                put("videoQuality", prefs.videoQuality.name)
                put("crossfadeSeconds", prefs.crossfadeSeconds)
                put("gaplessPlayback", prefs.gaplessPlayback)
                put("normalizeVolume", prefs.normalizeVolume)
                put("skipSilence", prefs.skipSilence)
                put("originIslandEnabled", prefs.originIslandEnabled)
                put("lyricsProviderMode", prefs.lyricsProviderMode.name)
                put("lyricsAnimationStyle", prefs.lyricsAnimationStyle.name)
                put("appLanguage", prefs.appLanguage.name)
                put("eqEnabled", prefs.eqEnabled)
                put("eqBandMode", prefs.eqBandMode.name)
                put("activeEqPresetId", prefs.activeEqPresetId)
                put("eqBands15", bandsArr)
                put("bassBoost", prefs.bassBoost.toDouble())
                put("trebleBoost", prefs.trebleBoost.toDouble())
                put("stereoBalance", prefs.stereoBalance.toDouble())
                put("virtualizer", prefs.virtualizer.toDouble())
                put("loudnessBoost", prefs.loudnessBoost.toDouble())
            })

            return root.toString()
        }
    }
}
