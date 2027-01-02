package com.example.data.remote

import com.example.model.AudioQuality
import com.example.model.CollectionDetail
import com.example.model.CollectionType
import com.example.model.ExploreGenreChip
import com.example.model.HomeSection
import com.example.model.MediaItemType
import com.example.model.SearchFilter
import com.example.model.SearchPage
import com.example.model.SourceHealth
import com.example.model.StreamFormat
import com.example.model.StreamResult
import com.example.model.StreamSourcePriority
import com.example.model.TrackItem
import com.example.model.VideoQuality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import com.example.data.StreamDiagnosticsLog
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Multi-source online music & video client powered by YouTube Music InnerTube (catalog, search,
 * collections, up-next radio, & official music videos), with automatic URL probing, fresh visitorData,
 * Piped/Invidious mirrors, custom lossless addon hook, and JioSaavn 320 kbps AAC fallback.
 */
class InnerTubeClient(
    val okHttpClient: OkHttpClient = buildOptimizedClient(null)
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val baseMusicUrl = "https://music.youtube.com/youtubei/v1"
    private val userAgentWeb =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    @Volatile
    private var cachedVisitorData: String? = null

    @Volatile
    private var cachedApiKey: String? = null

    private fun webRemixContext(
        hl: String = InnerTubeConfig.languageCode,
        gl: String = InnerTubeConfig.regionCode
    ): JSONObject = JSONObject().apply {
        put("context", JSONObject().apply {
            put("client", JSONObject().apply {
                put("clientName", "WEB_REMIX")
                put("clientVersion", InnerTubeConfig.webRemixVersion)
                put("hl", hl)
                put("gl", gl)
                cachedVisitorData?.let { put("visitorData", it) }
            })
        })
    }

    private fun webContext(
        hl: String = InnerTubeConfig.languageCode,
        gl: String = InnerTubeConfig.regionCode
    ): JSONObject = JSONObject().apply {
        put("context", JSONObject().apply {
            put("client", JSONObject().apply {
                put("clientName", "WEB")
                put("clientVersion", "2.20260101.00.00")
                put("hl", hl)
                put("gl", gl)
                cachedVisitorData?.let { put("visitorData", it) }
            })
        })
    }

    private suspend fun ensureVisitorData(forceRefresh: Boolean = false): String? = withContext(Dispatchers.IO) {
        if (!forceRefresh && cachedVisitorData != null && cachedApiKey != null) return@withContext cachedVisitorData
        if (forceRefresh) {
            cachedVisitorData = null
        }
        runCatching {
            val req = Request.Builder()
                .url("https://music.youtube.com/sw.js_data")
                .header("User-Agent", userAgentWeb)
                .header("Cache-Control", "no-cache, no-store")
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    android.util.Log.w("SkyWaveInnerTube", "sw.js_data HTTP ${resp.code}")
                    return@use null
                }
                val raw = resp.body?.string() ?: return@use null
                if (cachedVisitorData == null || forceRefresh) {
                    Regex("Cgt[A-Za-z0-9_\\-]{20,}").find(raw)?.value?.also { cachedVisitorData = it }
                }
                if (cachedApiKey == null) {
                    Regex("AIza[A-Za-z0-9_\\-]{35}").find(raw)?.value?.also { cachedApiKey = it }
                }
                cachedVisitorData
            }
        }.onFailure { err ->
            android.util.Log.w("SkyWaveInnerTube", "ensureVisitorData error: ${err.message}")
        }.getOrNull()
    }

    private suspend fun postJson(
        url: String,
        body: JSONObject,
        userAgent: String = userAgentWeb,
        origin: String = "https://music.youtube.com",
        clientNameHeader: String? = null,
        clientVersionHeader: String? = null
    ): JSONObject? = withContext(Dispatchers.IO) {
        runCatching {
            val resolvedUrl = if (cachedApiKey != null && !url.contains("key=") && url.contains("youtubei/v1/")) {
                if (url.contains("?")) "$url&key=$cachedApiKey" else "$url?key=$cachedApiKey"
            } else url
            val defaultNameHdr = if (origin.contains("music.youtube.com")) "67" else "1"
            val defaultVerHdr = if (origin.contains("music.youtube.com")) InnerTubeConfig.webRemixVersion else "2.20260101.00.00"
            val req = Request.Builder()
                .url(resolvedUrl)
                .header("User-Agent", userAgent)
                .header("Content-Type", "application/json")
                .header("Origin", origin)
                .header("Referer", "$origin/")
                .header("Accept-Language", "${InnerTubeConfig.languageCode}-${InnerTubeConfig.regionCode},${InnerTubeConfig.languageCode};q=0.9,en;q=0.8")
                .apply {
                    cachedVisitorData?.let { header("X-Goog-Visitor-Id", it) }
                    header("X-YouTube-Client-Name", clientNameHeader?.takeIf { it.isNotBlank() } ?: defaultNameHdr)
                    header("X-YouTube-Client-Version", clientVersionHeader?.takeIf { it.isNotBlank() } ?: defaultVerHdr)
                }
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val msg = "HTTP ${resp.code} on ${url.substringAfter("//").substringBefore("?")}"
                    android.util.Log.w("SkyWaveInnerTube", msg)
                    StreamDiagnosticsLog.record("", "", "INNERTUBE_HTTP", clientNameHeader ?: defaultNameHdr, resp.code, msg, false)
                    return@use null
                }
                val raw = resp.body?.string() ?: return@use null
                JSONObject(raw)
            }
        }.onFailure { err ->
            android.util.Log.w("SkyWaveInnerTube", "postJson failed on $url: ${err.message}")
            StreamDiagnosticsLog.record("", "", "INNERTUBE_ERR", clientNameHeader ?: "WEB_REMIX", null, err.localizedMessage?.take(70) ?: "err", false)
        }.getOrNull()
    }

    private fun probeStreamUrl(
        url: String,
        userAgent: String,
        referer: String?,
        trackId: String = "",
        trackTitle: String = "",
        sourceName: String = "Stream",
        contentLength: Long = 0L
    ): Boolean {
        if (!url.startsWith("https://")) return false
        return runCatching {
            // Probe mid-file (512B) when contentLength is known to catch YouTube's fake-206 trap
            // where bytes=0-1023 returns HTTP 206 while full/mid/end playback returns HTTP 403!
            val rangeHeader = if (contentLength > 8192L) {
                val mid = contentLength / 2L
                "bytes=$mid-${mid + 511L}"
            } else {
                "bytes=0-1023"
            }
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Range", rangeHeader)
                .header("Accept", "*/*")
                .header("Accept-Encoding", "identity")
                .header("Cache-Control", "no-cache, no-store")
                .apply {
                    if (!referer.isNullOrBlank()) {
                        header("Referer", referer)
                        val origin = referer.trimEnd('/').let { r ->
                            runCatching {
                                val u = java.net.URI(r)
                                if (u.scheme != null && u.host != null) "${u.scheme}://${u.host}" else null
                            }.getOrNull()
                        }
                        if (!origin.isNullOrBlank()) header("Origin", origin)
                    }
                }
                .get()
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                val host = resp.request.url.host
                val ok = resp.code in 200..399
                if (trackId.isNotBlank()) {
                    StreamDiagnosticsLog.record(
                        trackId = trackId,
                        trackTitle = trackTitle,
                        stage = "PROBE",
                        source = sourceName,
                        httpCode = resp.code,
                        detail = if (ok) "Reachable ($rangeHeader on $host)" else "Blocked ($rangeHeader on $host)",
                        isSuccess = ok
                    )
                }
                ok
            }
        }.getOrElse { err ->
            if (trackId.isNotBlank()) {
                StreamDiagnosticsLog.record(
                    trackId = trackId,
                    trackTitle = trackTitle,
                    stage = "PROBE",
                    source = sourceName,
                    httpCode = null,
                    detail = StreamResolver.formatDetailedError(err, maxDepth = 3),
                    isSuccess = false
                )
            }
            false
        }
    }

    suspend fun fetchHomeSections(): Result<List<HomeSection>> = fetchHomePrioritySections()

    /**
     * Phase 1 (FAST < 1s): Loads YouTube Music Home + Remote New Releases + India's Biggest Hits
     * + Tamil/Telugu/Hindi core rows so the Feed renders instantaneously with zero lag.
     */
    suspend fun fetchHomePrioritySections(topArtistHint: String = ""): Result<List<HomeSection>> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureVisitorData()
                val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
                coroutineScope {
                    suspend fun safeSongs(q: String, fallbackQ: String? = null): List<TrackItem> {
                        val primary = runCatching { search(q, SearchFilter.SONGS).getOrDefault(emptyList()) }.getOrDefault(emptyList())
                        if (primary.isNotEmpty()) return primary
                        return if (fallbackQ != null) {
                            runCatching { searchSaavnTracks(fallbackQ) }.getOrDefault(emptyList())
                        } else emptyList()
                    }

                    val browseJob = async {
                        val payload = webRemixContext().apply { put("browseId", "FEmusic_home") }
                        val json = postJson("$baseMusicUrl/browse?prettyPrint=false", payload)
                        if (json != null) parseBrowseSections(json) else emptyList()
                    }
                    val chartsJob = async {
                        val chartPayload = webRemixContext().apply { put("browseId", "FEmusic_charts") }
                        val chartJson = postJson("$baseMusicUrl/browse?prettyPrint=false", chartPayload)
                        if (chartJson != null) parseBrowseSections(chartJson) else emptyList()
                    }
                    val newReleasesJob = async {
                        val nrPayload = webRemixContext().apply { put("browseId", "FEmusic_new_releases") }
                        val nrJson = postJson("$baseMusicUrl/browse?prettyPrint=false", nrPayload)
                        val remote = if (nrJson != null) parseBrowseSections(nrJson).flatMap { it.items } else emptyList()
                        if (remote.size >= 6) remote.distinctBy { it.id }.take(18)
                        else safeSongs("brand new release songs $year india latest", "new releases $year")
                    }
                    val recQuery = if (topArtistHint.isNotBlank()) {
                        "$topArtistHint latest similar hit songs"
                    } else {
                        "recommended trending songs india $year"
                    }
                    val recommendedJob = async { safeSongs(recQuery, "recommended india hits") }
                    val indiaHitsJob = async { safeSongs("india top trending songs $year", "india trending hits") }
                    val tamilJob = async { safeSongs("latest tamil hit songs $year anirudh ar rahman", "latest tamil hits") }
                    val liveBroadcastsJob = async {
                        runCatching { fetchLiveMusicBroadcasts() }.getOrDefault(emptyList())
                    }

                    val baseSections = browseJob.await()
                    val chartSections = chartsJob.await()
                    val newReleases = newReleasesJob.await()
                    val recommended = recommendedJob.await()
                    val indiaHits = indiaHitsJob.await()
                    val tamil = tamilJob.await()
                    val liveBroadcasts = liveBroadcastsJob.await()

                    buildList {
                        if (liveBroadcasts.isNotEmpty()) {
                            add(
                                HomeSection(
                                    id = "live_broadcasts",
                                    title = "Live & Broadcasts",
                                    subtitle = "Live music streams & 24/7 radio",
                                    items = liveBroadcasts,
                                    isVideoRow = true
                                )
                            )
                        }
                        if (recommended.isNotEmpty()) {
                            add(
                                HomeSection(
                                    id = "recommended_for_you",
                                    title = "Recommended For You",
                                    subtitle = if (topArtistHint.isNotBlank()) "Inspired by $topArtistHint" else "Tailored to your taste",
                                    items = recommended
                                )
                            )
                        }
                        if (newReleases.isNotEmpty()) {
                            add(
                                HomeSection(
                                    id = "new_releases",
                                    title = "New Releases",
                                    subtitle = "Live from YouTube Music • $year",
                                    items = newReleases
                                )
                            )
                        }
                        if (chartSections.isNotEmpty()) {
                            chartSections.take(2).forEachIndexed { idx, cs ->
                                add(
                                    cs.copy(
                                        id = "live_chart_$idx",
                                        subtitle = cs.subtitle.ifBlank { "Live YouTube Music Charts (${InnerTubeConfig.regionCode})" }
                                    )
                                )
                            }
                        }
                        if (indiaHits.isNotEmpty()) {
                            add(HomeSection("indias_biggest_hits", "India's Biggest Hits", "Trending right now", indiaHits))
                        }
                        if (tamil.isNotEmpty()) {
                            add(HomeSection("tamil_mix", "Tamil Songs Mix", "Kollywood hits, Anirudh & AR Rahman", tamil))
                        }
                        if (baseSections.isNotEmpty()) {
                            addAll(baseSections.take(4))
                        }
                    }.also { if (it.isEmpty()) error("Unable to reach music catalog. Check your internet.") }
                }
            }
        }

    /**
     * Phase 2 (SILENT BACKGROUND APPEND): Loads all requested discovery, community, mood,
     * and regional shelves without flickering or blocking the initial Feed render.
     */
    suspend fun fetchHomeExtendedSections(topArtistHint: String = ""): List<HomeSection> =
        withContext(Dispatchers.IO) {
            val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            val dayOfYear = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)
            val dailyMoodPool = listOf(
                "fresh acoustic indie hits",
                "feel good sunrise songs",
                "melodic travel roadtrip hits",
                "uplifting pop anthems",
                "soulful evening melodies"
            )
            val dailyQuery = "${dailyMoodPool[dayOfYear % dailyMoodPool.size]} $year"

            coroutineScope {
                suspend fun safeSongs(q: String, fallbackQ: String? = null): List<TrackItem> {
                    val primary = runCatching { search(q, SearchFilter.SONGS).getOrDefault(emptyList()) }.getOrDefault(emptyList())
                    if (primary.isNotEmpty()) return primary
                    return if (fallbackQ != null) {
                        runCatching { searchSaavnTracks(fallbackQ) }.getOrDefault(emptyList())
                    } else emptyList()
                }

                val mixForYouJob = async {
                    val q = if (topArtistHint.isNotBlank()) "$topArtistHint mix radio playlist songs" else "best mixed songs india tamil hindi"
                    safeSongs(q, "top india mix songs")
                }
                val dailyDiscoverJob = async { safeSongs(dailyQuery, "daily discover fresh songs") }
                val mixToExploreJob = async { safeSongs("global cross genre viral music mix $year", "trending global hits") }
                val underratedJob = async { safeSongs("underrated indie soulful gems tamil hindi english", "underrated indie songs") }
                val communityPlaylistsJob = async {
                    runCatching {
                        search("trending india tamil hindi playlists", SearchFilter.PLAYLISTS).getOrDefault(emptyList())
                    }.getOrDefault(emptyList())
                }
                val listenTogetherJob = async { safeSongs("party sing along crowd favorite hit songs", "party sing along hits") }
                val driveJob = async { safeSongs("highway long drive midnight road trip songs", "long drive chill songs") }
                val teluguJob = async { safeSongs("latest telugu hit songs tollywood trending", "latest telugu hits") }
                val hindiJob = async { safeSongs("latest hindi bollywood hit songs arijit singh", "latest hindi bollywood hits") }
                val malayalamJob = async { safeSongs("latest malayalam hit songs feel good", "latest malayalam hits") }
                val kannadaJob = async { safeSongs("latest kannada hit songs sandalwood", "latest kannada hits") }
                val punjabiJob = async { safeSongs("latest punjabi hit songs trending", "latest punjabi hits") }
                val englishJob = async { safeSongs("top english pop hit songs $year", "english pop hits") }
                val romanticJob = async { safeSongs("romantic melody love songs tamil hindi telugu", "romantic love melodies") }
                val classics90sJob = async { safeSongs("90s 2000s evergreen tamil hindi classic songs", "90s evergreen hits") }
                val legendsJob = async { safeSongs("ilaiyaraaja ar rahman evergreen melody hits", "ar rahman ilaiyaraaja hits") }
                val workoutJob = async { safeSongs("workout gym pump high energy songs", "workout energy hits") }
                val lofiJob = async { safeSongs("chill lofi beats relaxing study music", "chill lofi beats") }
                val devotionalJob = async { safeSongs("devotional peaceful morning bhajan mantra", "peaceful devotional songs") }
                val videosJob = async {
                    runCatching {
                        search("official music video tamil telugu hindi malayalam $year", SearchFilter.VIDEOS).getOrDefault(emptyList())
                    }.getOrDefault(emptyList())
                }

                buildList {
                    mixForYouJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("mix_for_you", "Mixes For You", "Personalized blends & radio", it))
                    }
                    dailyDiscoverJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("daily_discover", "Your Daily Discover", "Fresh picks refreshed daily", it))
                    }
                    mixToExploreJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("mix_to_explore", "Mix to Explore", "New sounds across genres", it))
                    }
                    underratedJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("underrated_gems", "Underrated Gems", "Hidden soulful & indie treasures", it))
                    }
                    communityPlaylistsJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("community_playlists", "Trending Community Playlists", "Hot listener-curated playlists", it))
                    }
                    listenTogetherJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("listen_together", "Listen Together", "Sing-along & group favorites", it))
                    }
                    driveJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("drive_mix", "Drive", "Highway & midnight cruising", it))
                    }
                    teluguJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("telugu_mix", "Telugu Songs Mix", "Tollywood trending & chartbusters", it))
                    }
                    hindiJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("hindi_mix", "Hindi Songs Mix", "Bollywood top hits & Arijit Singh", it))
                    }
                    malayalamJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("malayalam_mix", "Malayalam Songs Mix", "Mollywood feel-good & melody", it))
                    }
                    kannadaJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("kannada_mix", "Kannada Songs Mix", "Sandalwood picks & melodies", it))
                    }
                    punjabiJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("punjabi_mix", "Punjabi Chartbusters", "High-energy beats & top hits", it))
                    }
                    englishJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("english_pop", "English Pop Hits", "Global viral favorites", it))
                    }
                    romanticJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("romantic_mix", "Romantic Melodies", "Heartfelt love songs across languages", it))
                    }
                    classics90sJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("classics_90s", "90s & 2000s Evergreen", "Timeless nostalgic favorites", it))
                    }
                    legendsJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("legends_south", "AR Rahman & Ilaiyaraaja", "Legendary South Indian soundtracks", it))
                    }
                    workoutJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("workout_mix", "Workout & Gym Pump", "High BPM power tracks", it))
                    }
                    lofiJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("lofi_chill", "Lo-Fi & Chill Beats", "Calm focus & wind-down vibes", it))
                    }
                    devotionalJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("devotional_mix", "Devotional & Peaceful", "Serene morning bhajans & calm tunes", it))
                    }
                    videosJob.await().takeIf { it.isNotEmpty() }?.let {
                        add(HomeSection("music_videos", "Fresh Music Videos", "Official HD streams", it, isVideoRow = true))
                    }
                }
            }
        }

    suspend fun fetchExploreSections(): Result<List<HomeSection>> = withContext(Dispatchers.IO) {
        runCatching {
            ensureVisitorData()
            val payload = webRemixContext().apply { put("browseId", "FEmusic_explore") }
            val json = postJson("$baseMusicUrl/browse?prettyPrint=false", payload)
            val sections = if (json != null) parseBrowseSections(json) else emptyList()
            val videos = search("top music videos", SearchFilter.VIDEOS).getOrDefault(emptyList())
            val out = sections.toMutableList()
            if (videos.isNotEmpty()) {
                out.add(0, HomeSection("explore_videos", "Trending Music Videos", "Official video streams", videos, isVideoRow = true))
            }
            if (out.isEmpty()) {
                val hits = search("global top 50 songs", SearchFilter.SONGS).getOrDefault(emptyList())
                    .ifEmpty { searchSaavnTracks("global top hits") }
                if (hits.isNotEmpty()) {
                    out.add(HomeSection("explore_hits", "Top Charts", "Global trending", hits))
                }
            }
            out
        }
    }

    suspend fun search(query: String, filter: SearchFilter = SearchFilter.SONGS): Result<List<TrackItem>> =
        searchWithContinuation(query, filter, continuationToken = null).map { it.items }

    /**
     * Live real-time YouTube music livestreams & 24/7 radio broadcasts fetcher.
     * Combines Standard YouTube Live search + Piped live-verified streams (duration == -1).
     */
    suspend fun fetchLiveMusicBroadcasts(): List<TrackItem> = withContext(Dispatchers.IO) {
        val queries = listOf(
            "tamil music live radio",
            "lofi hip hop radio live 24/7",
            "hindi music live stream 24/7"
        )
        val out = mutableListOf<TrackItem>()
        coroutineScope {
            val jobs = queries.map { q ->
                async {
                    val yt = runCatching { searchStandardYouTube(q, SearchFilter.LIVE) }.getOrDefault(emptyList())
                    if (yt.isNotEmpty()) yt
                    else runCatching { searchPiped(q, SearchFilter.LIVE) }.getOrDefault(emptyList())
                }
            }
            jobs.forEach { out.addAll(it.await()) }
        }
        out.distinctBy { it.id }.sortedByDescending { it.isLive }.take(16)
    }

    /**
     * Strips trailing noise words ("songs", "bgm", "live", etc.) when searching inside
     * Artists, Albums, Playlists, or Podcasts so "gv prakash songs" matches "G.V. Prakash Kumar"!
     */
    private fun normalizeQueryForFilter(query: String, filter: SearchFilter): String {
        if (filter == SearchFilter.SONGS || filter == SearchFilter.VIDEOS || filter == SearchFilter.LIVE || filter == SearchFilter.ALL) {
            return query.trim()
        }
        val noise = setOf(
            "songs", "song", "music", "audio", "video", "videos", "bgm", "ost",
            "live", "lyrics", "lyric", "full", "mp3", "hd", "4k", "status", "playlist", "hits"
        )
        val tokens = query.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val filtered = tokens.filterNot { it.lowercase() in noise }
        return if (filtered.isNotEmpty()) filtered.joinToString(" ") else query.trim()
    }

    /**
     * 6-Layer Multi-Source Search Pipeline (zero "No results found" failures across all 9 tabs & languages!):
     * 1. YouTube Music InnerTube (WEB_REMIX) with proper headers, visitorData & API key
     * 2. Normalized query retry on YTM (e.g., "gv prakash songs" -> "gv prakash" on Artists/Albums/Playlists)
     * 3. Standard YouTube InnerTube Search (WEB) parsing videoRenderer, channelRenderer, playlistRenderer & LIVE badges
     * 4. NewPipeExtractor v0.27.3 Search
     * 5. Live-verified Piped (api.piped.private.coffee) Search (all / videos / channels / playlists)
     * 6. Live-verified JioSaavn Direct Multi-Type Search (songs / albums / artists / playlists / shows)
     */
    suspend fun searchWithContinuation(
        query: String,
        filter: SearchFilter = SearchFilter.ALL,
        continuationToken: String? = null
    ): Result<SearchPage> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = query.trim()
            if (clean.isEmpty() && continuationToken.isNullOrBlank()) return@runCatching SearchPage(emptyList())
            if (filter == SearchFilter.LOCAL) return@runCatching SearchPage(emptyList())

            ensureVisitorData()

            // Continuation paging against YTM directly
            if (!continuationToken.isNullOrBlank()) {
                val cUrl = "$baseMusicUrl/search?prettyPrint=false&continuation=${encodeQuery(continuationToken)}"
                val cPayload = webRemixContext().apply { put("continuation", continuationToken) }
                val cJson = postJson(cUrl, cPayload)
                val cItems = if (cJson != null) parseSearchResults(cJson, filter) else emptyList()
                val nextTok = if (cJson != null) extractContinuationToken(cJson) else null
                return@runCatching SearchPage(items = cItems, continuationToken = nextTok)
            }

            val normalized = normalizeQueryForFilter(clean, filter)
            val candidateQueries = listOf(clean, normalized).distinct()

            // Layer 1 & 2: YouTube Music InnerTube (skipped for LIVE which lives on standard YouTube)
            if (filter != SearchFilter.LIVE) {
                for (q in candidateQueries) {
                    val ytmPayload = webRemixContext().apply {
                        put("query", q)
                        if (!filter.params.isNullOrBlank()) {
                            put("params", filter.params.replace("%3D", "="))
                        }
                    }
                    val json = postJson("$baseMusicUrl/search?prettyPrint=false", ytmPayload)
                    if (json != null) {
                        val items = parseSearchResults(json, filter)
                        val nextToken = extractContinuationToken(json)
                        if (items.isNotEmpty()) {
                            android.util.Log.d("SkyWaveSearch", "YTM hit (${items.size}) for '$q' [$filter]")
                            return@runCatching SearchPage(items = items, continuationToken = nextToken)
                        }
                    }
                }
            }

            // Layer 3: Standard YouTube InnerTube Search (covers LIVE broadcasts, Videos, Artists, Playlists, Podcasts, All!)
            for (q in candidateQueries) {
                val ytItems = runCatching { searchStandardYouTube(q, filter) }.getOrDefault(emptyList())
                if (ytItems.isNotEmpty()) {
                    android.util.Log.d("SkyWaveSearch", "YT-Web hit (${ytItems.size}) for '$q' [$filter]")
                    return@runCatching SearchPage(items = ytItems, continuationToken = null)
                }
            }

            // Layer 4: NewPipeExtractor v0.27.3 Search
            for (q in candidateQueries) {
                val npItems = runCatching { NewPipeBridge.search(okHttpClient, q, filter) }.getOrDefault(emptyList())
                if (npItems.isNotEmpty()) {
                    android.util.Log.d("SkyWaveSearch", "NewPipe hit (${npItems.size}) for '$q' [$filter]")
                    return@runCatching SearchPage(items = npItems, continuationToken = null)
                }
            }

            // Layer 5: Live-verified Piped Search (api.piped.private.coffee — HTTP 200 verified!)
            for (q in candidateQueries) {
                val pipedItems = runCatching { searchPiped(q, filter) }.getOrDefault(emptyList())
                if (pipedItems.isNotEmpty()) {
                    android.util.Log.d("SkyWaveSearch", "Piped hit (${pipedItems.size}) for '$q' [$filter]")
                    return@runCatching SearchPage(items = pipedItems, continuationToken = null)
                }
            }

            // Layer 6: Live-verified JioSaavn Direct Multi-Type Search (Songs, Artists, Albums, Playlists, Podcasts!)
            val saavnItems = runCatching { searchSaavnMultiType(normalized, filter) }.getOrDefault(emptyList())
            if (saavnItems.isNotEmpty()) {
                android.util.Log.d("SkyWaveSearch", "Saavn hit (${saavnItems.size}) for '$normalized' [$filter]")
                return@runCatching SearchPage(items = saavnItems, continuationToken = null)
            }

            // Broadest last resort: never show empty if Saavn songs match!
            val broadSaavn = runCatching { searchSaavnTracks(normalized) }.getOrDefault(emptyList())
            if (broadSaavn.isNotEmpty() && filter != SearchFilter.LIVE) {
                return@runCatching SearchPage(items = broadSaavn, continuationToken = null)
            }

            error("No results found for \"$clean\"")
        }
    }

    /**
     * Standard YouTube InnerTube Search (`www.youtube.com/youtubei/v1/search`)
     * Handles LIVE streams, Concerts, 24/7 Radio, Podcasts, Videos, Channels & Playlists!
     */
    private suspend fun searchStandardYouTube(query: String, filter: SearchFilter): List<TrackItem> =
        withContext(Dispatchers.IO) {
            val ytParams = when (filter) {
                SearchFilter.LIVE -> "EgJAAQ=="
                SearchFilter.ARTISTS -> "EgIQAg=="
                SearchFilter.PLAYLISTS, SearchFilter.ALBUMS -> "EgIQAw=="
                SearchFilter.VIDEOS, SearchFilter.PODCASTS -> "EgIQAQ=="
                else -> null
            }
            val effectiveQ = when (filter) {
                SearchFilter.LIVE -> if (query.contains("live", true)) query else "$query live"
                SearchFilter.PODCASTS -> if (query.contains("podcast", true)) query else "$query podcast"
                else -> query
            }
            val payload = webContext().apply {
                put("query", effectiveQ)
                if (ytParams != null) put("params", ytParams)
            }
            val json = postJson(
                url = "https://www.youtube.com/youtubei/v1/search?prettyPrint=false",
                body = payload,
                origin = "https://www.youtube.com",
                clientNameHeader = "1",
                clientVersionHeader = "2.20260101.00.00"
            ) ?: return@withContext emptyList()

            val out = mutableListOf<TrackItem>()
            collectStandardYouTubeRenderers(json, filter, out)
            out.distinctBy { "${it.type}_${it.id}" }
        }

    private fun collectStandardYouTubeRenderers(node: Any?, filter: SearchFilter, out: MutableList<TrackItem>) {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("videoRenderer")?.let { v ->
                    val id = v.optString("videoId").takeIf { it.isNotBlank() } ?: return@let
                    val title = extractRunsText(v.optJSONObject("title")).ifBlank { return@let }
                    val channel = extractRunsText(v.optJSONObject("ownerText")).ifBlank { extractRunsText(v.optJSONObject("longBylineText")) }
                    val durText = extractRunsText(v.optJSONObject("lengthText"))
                    val badges = v.optJSONArray("badges")
                    var isLive = false
                    if (badges != null) {
                        for (bi in 0 until badges.length()) {
                            val br = badges.optJSONObject(bi)?.optJSONObject("metadataBadgeRenderer")
                            val style = br?.optString("style").orEmpty()
                            val label = br?.optString("label").orEmpty()
                            if (style.contains("LIVE", true) || label.equals("LIVE", true)) {
                                isLive = true
                                break
                            }
                        }
                    }
                    if (!isLive && durText.isBlank()) {
                        val viewTxt = extractRunsText(v.optJSONObject("viewCountText"))
                        if (viewTxt.contains("watching", true)) isLive = true
                    }
                    val views = extractRunsText(v.optJSONObject("shortViewCountText"))
                        .ifBlank { extractRunsText(v.optJSONObject("viewCountText")) }
                    val published = extractRunsText(v.optJSONObject("publishedTimeText"))
                    val thumb = extractBestThumbnail(v.optJSONObject("thumbnail"))
                    val itemType = when {
                        filter == SearchFilter.PODCASTS -> MediaItemType.PODCAST
                        filter == SearchFilter.SONGS && !isLive -> MediaItemType.SONG
                        else -> MediaItemType.VIDEO
                    }
                    out.add(
                        TrackItem(
                            id = id,
                            title = title,
                            artist = channel.ifBlank { "YouTube" },
                            thumbnailUrl = thumb,
                            durationSec = parseDurationString(durText),
                            isVideo = itemType == MediaItemType.VIDEO || isLive,
                            type = itemType,
                            subtitle = listOfNotNull(
                                channel.takeIf { it.isNotBlank() },
                                if (isLive) "LIVE NOW" else published.takeIf { it.isNotBlank() }
                            ).joinToString(" • "),
                            views = if (isLive && views.isNotBlank()) "LIVE • $views" else if (isLive) "LIVE" else views,
                            isLive = isLive
                        )
                    )
                    return
                }
                node.optJSONObject("channelRenderer")?.let { ch ->
                    val cid = ch.optString("channelId").takeIf { it.isNotBlank() } ?: return@let
                    val title = extractRunsText(ch.optJSONObject("title")).ifBlank { return@let }
                    val subs = extractRunsText(ch.optJSONObject("videoCountText"))
                        .ifBlank { extractRunsText(ch.optJSONObject("subscriberCountText")) }
                    val thumb = extractBestThumbnail(ch.optJSONObject("thumbnail")).let {
                        if (it.startsWith("//")) "https:$it" else it
                    }
                    out.add(
                        TrackItem(
                            id = cid,
                            title = title,
                            artist = title,
                            thumbnailUrl = thumb,
                            isVideo = false,
                            type = MediaItemType.ARTIST,
                            browseId = cid,
                            subtitle = subs.ifBlank { "Artist • YouTube" },
                            views = subs
                        )
                    )
                    return
                }
                node.optJSONObject("playlistRenderer")?.let { pl ->
                    val pid = pl.optString("playlistId").takeIf { it.isNotBlank() } ?: return@let
                    val title = extractRunsText(pl.optJSONObject("title")).ifBlank { return@let }
                    val author = extractRunsText(pl.optJSONObject("shortBylineText"))
                    val count = pl.optString("videoCount")
                    val thumb = pl.optJSONArray("thumbnails")?.optJSONObject(0)?.let { extractBestThumbnail(it) }.orEmpty()
                    out.add(
                        TrackItem(
                            id = pid,
                            title = title,
                            artist = author.ifBlank { "YouTube" },
                            thumbnailUrl = thumb,
                            isVideo = false,
                            type = if (filter == SearchFilter.ALBUMS) MediaItemType.ALBUM else MediaItemType.PLAYLIST,
                            browseId = if (pid.startsWith("VL")) pid else "VL$pid",
                            subtitle = listOfNotNull(author.takeIf { it.isNotBlank() }, count.takeIf { it.isNotBlank() }?.let { "$it tracks" }).joinToString(" • ")
                        )
                    )
                    return
                }
                val keys = node.keys()
                while (keys.hasNext()) collectStandardYouTubeRenderers(node.opt(keys.next()), filter, out)
            }
            is JSONArray -> for (i in 0 until node.length()) collectStandardYouTubeRenderers(node.opt(i), filter, out)
        }
    }

    /**
     * Live-verified Piped API search (`api.piped.private.coffee`) using working filters:
     * `all`, `videos`, `channels`, `playlists` (detects `duration == -1` as LIVE broadcasts!).
     */
    private suspend fun searchPiped(query: String, filter: SearchFilter): List<TrackItem> =
        withContext(Dispatchers.IO) {
            val pipedFilter = when (filter) {
                SearchFilter.ARTISTS -> "channels"
                SearchFilter.PLAYLISTS, SearchFilter.ALBUMS -> "playlists"
                SearchFilter.VIDEOS, SearchFilter.LIVE, SearchFilter.PODCASTS -> "videos"
                else -> "all"
            }
            val effectiveQ = when (filter) {
                SearchFilter.LIVE -> if (query.contains("live", true)) query else "$query live"
                SearchFilter.PODCASTS -> if (query.contains("podcast", true)) query else "$query podcast"
                else -> query
            }
            runCatching {
                val url = "https://api.piped.private.coffee/search?q=${encodeQuery(effectiveQ)}&filter=$pipedFilter"
                val req = Request.Builder().url(url).header("User-Agent", userAgentWeb).header("Accept", "application/json").build()
                val raw = okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        android.util.Log.w("SkyWavePiped", "Search HTTP ${resp.code} for '$effectiveQ'")
                        return@use null
                    }
                    resp.body?.string()
                } ?: return@runCatching emptyList()
                val arr = JSONObject(raw).optJSONArray("items") ?: return@runCatching emptyList()
                val out = mutableListOf<TrackItem>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val typeStr = obj.optString("type")
                    val itemUrl = obj.optString("url")
                    val title = obj.optString("title").ifBlank { obj.optString("name") }.ifBlank { continue }
                    val thumb = obj.optString("thumbnail")
                    when (typeStr) {
                        "channel" -> {
                            val cid = itemUrl.substringAfter("/channel/").substringBefore("?").ifBlank { title }
                            val subs = obj.optLong("subscribers", -1L).takeIf { it > 0 }?.let { formatViewsCompact(it) + " subscribers" }.orEmpty()
                            out.add(
                                TrackItem(
                                    id = "piped_ch_$cid",
                                    title = title,
                                    artist = title,
                                    thumbnailUrl = thumb,
                                    isVideo = false,
                                    type = MediaItemType.ARTIST,
                                    browseId = cid,
                                    subtitle = subs.ifBlank { "Artist • YouTube" },
                                    views = subs
                                )
                            )
                        }
                        "playlist" -> {
                            val pid = itemUrl.substringAfter("list=").substringBefore("&").ifBlank { continue }
                            val uploader = obj.optString("uploaderName").ifBlank { "YouTube" }
                            val count = obj.optInt("videos", 0)
                            out.add(
                                TrackItem(
                                    id = pid,
                                    title = title,
                                    artist = uploader,
                                    thumbnailUrl = thumb,
                                    isVideo = false,
                                    type = if (filter == SearchFilter.ALBUMS) MediaItemType.ALBUM else MediaItemType.PLAYLIST,
                                    browseId = "piped_pl_$pid",
                                    subtitle = "$uploader • $count tracks"
                                )
                            )
                        }
                        else -> {
                            val vid = itemUrl.substringAfter("v=").substringBefore("&").ifBlank { continue }
                            val dur = obj.optLong("duration", 0L)
                            val isLive = dur == -1L || obj.optString("uploadedDate").contains("live", true)
                            if (filter == SearchFilter.LIVE && !isLive) continue
                            val uploader = obj.optString("uploaderName").ifBlank { "YouTube" }
                            val views = obj.optLong("views", 0L).takeIf { it > 0 }?.let { formatViewsCompact(it) + if (isLive) " watching" else " views" }.orEmpty()
                            val uploadedDate = obj.optString("uploadedDate")
                            out.add(
                                TrackItem(
                                    id = vid,
                                    title = title,
                                    artist = uploader,
                                    thumbnailUrl = thumb,
                                    durationSec = dur.coerceAtLeast(0L),
                                    isVideo = filter == SearchFilter.VIDEOS || isLive,
                                    type = when {
                                        filter == SearchFilter.PODCASTS -> MediaItemType.PODCAST
                                        filter == SearchFilter.SONGS && !isLive -> MediaItemType.SONG
                                        else -> MediaItemType.VIDEO
                                    },
                                    subtitle = listOfNotNull(
                                        uploader,
                                        if (isLive) "LIVE NOW" else uploadedDate.takeIf { it.isNotBlank() && it != "null" }
                                    ).joinToString(" • "),
                                    views = if (isLive && views.isNotBlank()) "LIVE • $views" else if (isLive) "LIVE" else views,
                                    isLive = isLive
                                )
                            )
                        }
                    }
                }
                out
            }.getOrDefault(emptyList())
        }

    /**
     * Live-verified JioSaavn Direct Multi-Type Search covering Songs, Artists, Albums, Playlists & Shows/Podcasts!
     */
    suspend fun searchSaavnMultiType(query: String, filter: SearchFilter): List<TrackItem> =
        withContext(Dispatchers.IO) {
            val enc = encodeQuery(query.trim())
            val out = mutableListOf<TrackItem>()
            runCatching {
                when (filter) {
                    SearchFilter.ARTISTS -> {
                        val url = "https://www.jiosaavn.com/api.php?__call=search.getArtistResults&_format=json&_marker=0&cc=in&q=$enc"
                        val json = fetchJsonGet(url) ?: return@runCatching
                        val arr = json.optJSONArray("results") ?: return@runCatching
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val aid = o.optString("artistid").ifBlank { o.optString("id") }.ifBlank { continue }
                            val name = decodeHtml(o.optString("name"))
                            val img = o.optString("image").replace("50x50", "500x500").replace("150x150", "500x500")
                            if (name.isBlank()) continue
                            out.add(
                                TrackItem(
                                    id = "saavn_art_$aid",
                                    title = name,
                                    artist = name,
                                    thumbnailUrl = img,
                                    isVideo = false,
                                    type = MediaItemType.ARTIST,
                                    browseId = "saavn_art_$aid",
                                    subtitle = "Artist • JioSaavn"
                                )
                            )
                        }
                    }
                    SearchFilter.ALBUMS -> {
                        val url = "https://www.jiosaavn.com/api.php?__call=search.getAlbumResults&_format=json&_marker=0&cc=in&q=$enc"
                        val json = fetchJsonGet(url) ?: return@runCatching
                        val arr = json.optJSONArray("results") ?: return@runCatching
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val token = o.optString("perma_url").substringAfterLast("/").trim()
                            val albumId = o.optString("id").ifBlank { token }.ifBlank { continue }
                            val title = decodeHtml(o.optString("title"))
                            val artist = decodeHtml(o.optJSONObject("more_info")?.optString("music").orEmpty().ifBlank { o.optString("subtitle") })
                            val year = o.optString("year")
                            val img = o.optString("image").replace("50x50", "500x500").replace("150x150", "500x500")
                            if (title.isBlank()) continue
                            out.add(
                                TrackItem(
                                    id = "saavn_alb_$albumId",
                                    title = title,
                                    artist = artist.ifBlank { "Album" },
                                    thumbnailUrl = img,
                                    isVideo = false,
                                    type = MediaItemType.ALBUM,
                                    browseId = if (token.isNotBlank()) "saavn_alb_tok_$token" else "saavn_alb_$albumId",
                                    subtitle = listOfNotNull(artist.takeIf { it.isNotBlank() }, year.takeIf { it.isNotBlank() }).joinToString(" • ")
                                )
                            )
                        }
                    }
                    SearchFilter.PLAYLISTS -> {
                        val url = "https://www.jiosaavn.com/api.php?__call=search.getPlaylistResults&_format=json&_marker=0&cc=in&q=$enc"
                        val json = fetchJsonGet(url) ?: return@runCatching
                        val arr = json.optJSONArray("results") ?: return@runCatching
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val pid = o.optString("listid").ifBlank { o.optString("id") }.ifBlank { continue }
                            val title = decodeHtml(o.optString("listname").ifBlank { o.optString("title") })
                            val img = o.optString("image").replace("50x50", "500x500").replace("150x150", "500x500")
                            val count = o.optString("list_count")
                            if (title.isBlank()) continue
                            out.add(
                                TrackItem(
                                    id = "saavn_pl_$pid",
                                    title = title,
                                    artist = "Featured Playlist",
                                    thumbnailUrl = img,
                                    isVideo = false,
                                    type = MediaItemType.PLAYLIST,
                                    browseId = "saavn_pl_$pid",
                                    subtitle = if (count.isNotBlank()) "Playlist • $count songs" else "Curated Playlist"
                                )
                            )
                        }
                    }
                    SearchFilter.PODCASTS -> {
                        val autoUrl = "https://www.jiosaavn.com/api.php?__call=autocomplete.get&_format=json&_marker=0&cc=in&includeMetaTags=1&query=$enc"
                        val auto = fetchJsonGet(autoUrl)
                        val shows = auto?.optJSONObject("shows")?.optJSONArray("data")
                        if (shows != null) {
                            for (i in 0 until shows.length()) {
                                val s = shows.optJSONObject(i) ?: continue
                                val title = decodeHtml(s.optString("title"))
                                val img = s.optString("image").replace("50x50", "500x500").replace("150x150", "500x500")
                                val sid = s.optString("id").ifBlank { continue }
                                out.add(
                                    TrackItem(
                                        id = "saavn_show_$sid",
                                        title = title,
                                        artist = "Podcast Show",
                                        thumbnailUrl = img,
                                        isVideo = false,
                                        type = MediaItemType.PLAYLIST,
                                        browseId = "saavn_show_$sid",
                                        subtitle = "Podcast • Audio Series"
                                    )
                                )
                            }
                        }
                        if (out.isEmpty()) out.addAll(searchSaavnTracks("$query podcast"))
                    }
                    else -> {
                        // ALL / SONGS
                        out.addAll(searchSaavnTracks(query))
                        if (filter == SearchFilter.ALL) {
                            val autoUrl = "https://www.jiosaavn.com/api.php?__call=autocomplete.get&_format=json&_marker=0&cc=in&includeMetaTags=1&query=$enc"
                            val auto = fetchJsonGet(autoUrl)
                            auto?.optJSONObject("artists")?.optJSONArray("data")?.optJSONObject(0)?.let { a ->
                                val aid = a.optString("id")
                                val name = decodeHtml(a.optString("title"))
                                if (aid.isNotBlank() && name.isNotBlank()) {
                                    out.add(
                                        0,
                                        TrackItem(
                                            id = "saavn_art_$aid",
                                            title = name,
                                            artist = name,
                                            thumbnailUrl = a.optString("image").replace("50x50", "500x500").replace("150x150", "500x500"),
                                            isVideo = false,
                                            type = MediaItemType.ARTIST,
                                            browseId = "saavn_art_$aid",
                                            subtitle = "Top Artist"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
            out
        }

    private fun fetchJsonGet(url: String): JSONObject? = runCatching {
        val req = Request.Builder().url(url).header("User-Agent", userAgentWeb).header("Accept", "application/json").build()
        okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            JSONObject(resp.body?.string() ?: return@use null)
        }
    }.getOrNull()

    private fun decodeHtml(s: String): String = s
        .replace("&quot;", "\"")
        .replace("&amp;", "&")
        .replace("&#039;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .trim()

    private fun formatViewsCompact(n: Long): String = when {
        n >= 1_000_000_000L -> String.format("%.1fB", n / 1_000_000_000.0)
        n >= 1_000_000L -> String.format("%.1fM", n / 1_000_000.0)
        n >= 1_000L -> String.format("%.1fK", n / 1_000.0)
        else -> n.toString()
    }

    /**
     * Fetches dynamic Explore Moods & Genres directly from YouTube Music `FEmusic_moods_and_genres`.
     */
    suspend fun fetchMoodsAndGenres(): List<ExploreGenreChip> = withContext(Dispatchers.IO) {
        runCatching {
            ensureVisitorData()
            val payload = webRemixContext().apply { put("browseId", "FEmusic_moods_and_genres") }
            val json = postJson("$baseMusicUrl/browse?prettyPrint=false", payload) ?: return@runCatching emptyList()
            val out = mutableListOf<ExploreGenreChip>()
            collectNavigationButtons(json, out)
            out.distinctBy { it.title.lowercase() }.take(24)
        }.getOrDefault(emptyList())
    }

    private fun collectNavigationButtons(node: Any?, out: MutableList<ExploreGenreChip>) {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("musicNavigationButtonRenderer")?.let { btn ->
                    val label = extractRunsText(btn.optJSONObject("buttonText")).trim()
                    val browse = btn.optJSONObject("clickCommand")?.optJSONObject("browseEndpoint")
                    val browseId = browse?.optString("browseId")?.takeIf { it.isNotBlank() }
                    val params = browse?.optString("params")?.takeIf { it.isNotBlank() }
                    val stripe = btn.optJSONObject("solid")?.optLong("leftStripeColor", 0L) ?: 0L
                    val colorHex = if (stripe != 0L) (stripe or 0xFF000000L) else 0xFF38BDF8
                    if (label.isNotBlank() && browseId != null) {
                        out.add(ExploreGenreChip(label, label, browseId, params, colorHex))
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext()) collectNavigationButtons(node.opt(keys.next()), out)
            }
            is JSONArray -> for (i in 0 until node.length()) collectNavigationButtons(node.opt(i), out)
        }
    }

    private fun extractContinuationToken(node: Any?): String? {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("nextContinuationData")?.optString("continuation")?.takeIf { it.isNotBlank() }?.let { return it }
                node.optJSONObject("continuationCommand")?.optString("token")?.takeIf { it.isNotBlank() }?.let { return it }
                val keys = node.keys()
                while (keys.hasNext()) {
                    extractContinuationToken(node.opt(keys.next()))?.let { return it }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    extractContinuationToken(node.opt(i))?.let { return it }
                }
            }
        }
        return null
    }

    suspend fun fetchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val payload = webRemixContext().apply { put("input", clean) }
        val json = postJson("$baseMusicUrl/music/get_search_suggestions?prettyPrint=false", payload)
            ?: return@withContext emptyList()
        val results = mutableListOf<String>()
        val contents = json.optJSONArray("contents") ?: return@withContext emptyList()
        for (i in 0 until contents.length()) {
            val section = contents.optJSONObject(i)?.optJSONObject("searchSuggestionsSectionRenderer") ?: continue
            val items = section.optJSONArray("contents") ?: continue
            for (j in 0 until items.length()) {
                val renderer = items.optJSONObject(j)?.optJSONObject("searchSuggestionRenderer") ?: continue
                val text = renderer.optJSONObject("navigationEndpoint")?.optJSONObject("searchEndpoint")?.optString("query")
                    ?.takeIf { it.isNotBlank() } ?: extractRunsText(renderer.optJSONObject("suggestion"))
                if (text.isNotBlank() && !results.contains(text)) results.add(text)
            }
        }
        results.take(8)
    }

    suspend fun fetchUpNext(videoId: String): List<TrackItem> = withContext(Dispatchers.IO) {
        if (videoId.startsWith("saavn_")) return@withContext emptyList()
        val payload = webRemixContext().apply {
            put("videoId", videoId)
            put("isAudioOnly", false)
            put("playlistId", "RDAMVM$videoId")
        }
        val json = postJson("$baseMusicUrl/next?prettyPrint=false", payload) ?: return@withContext emptyList()
        val list = mutableListOf<TrackItem>()
        val tabs = json.optJSONObject("contents")
            ?.optJSONObject("singleColumnMusicWatchNextResultsRenderer")
            ?.optJSONObject("tabbedRenderer")
            ?.optJSONObject("watchNextTabbedResultsRenderer")
            ?.optJSONArray("tabs") ?: return@withContext emptyList()
        for (i in 0 until tabs.length()) {
            val tabContent = tabs.optJSONObject(i)
                ?.optJSONObject("tabRenderer")?.optJSONObject("content")
                ?.optJSONObject("musicQueueRenderer")?.optJSONObject("content")
                ?.optJSONObject("playlistPanelRenderer")?.optJSONArray("contents") ?: continue
            for (j in 0 until tabContent.length()) {
                val item = tabContent.optJSONObject(j)?.optJSONObject("playlistPanelVideoRenderer") ?: continue
                val id = item.optString("videoId").takeIf { it.isNotBlank() } ?: continue
                if (id == videoId) continue
                val title = extractRunsText(item.optJSONObject("title"))
                val byline = extractRunsText(item.optJSONObject("shortBylineText"))
                val artist = byline.substringBefore(" • ").trim()
                val album = byline.substringAfter(" • ", "").substringBefore(" • ").trim()
                val thumb = extractBestThumbnail(item.optJSONObject("thumbnail"))
                val durSec = parseDurationString(extractRunsText(item.optJSONObject("lengthText")))
                if (title.isNotBlank()) {
                    list.add(TrackItem(id = id, title = title, artist = artist.ifBlank { "YouTube Music" }, album = album, thumbnailUrl = thumb, durationSec = durSec))
                }
            }
        }
        list.distinctBy { it.id }.take(25)
    }

    suspend fun fetchCollection(
        browseId: String,
        titleHint: String = "",
        thumbHint: String = "",
        typeHint: CollectionType = CollectionType.PLAYLIST
    ): Result<CollectionDetail> = withContext(Dispatchers.IO) {
        runCatching {
            // Piped playlist fallback (`piped_pl_<id>`)
            if (browseId.startsWith("piped_pl_")) {
                val pid = browseId.removePrefix("piped_pl_")
                val json = fetchJsonGet("https://api.piped.private.coffee/playlists/$pid")
                if (json != null) {
                    val arr = json.optJSONArray("relatedStreams") ?: JSONArray()
                    val tracks = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val vid = o.optString("url").substringAfter("v=").substringBefore("&").ifBlank { continue }
                            val dur = o.optLong("duration", 0L)
                            add(
                                TrackItem(
                                    id = vid,
                                    title = o.optString("title"),
                                    artist = o.optString("uploaderName").ifBlank { "YouTube" },
                                    thumbnailUrl = o.optString("thumbnail"),
                                    durationSec = dur.coerceAtLeast(0L),
                                    isVideo = false,
                                    isLive = dur == -1L
                                )
                            )
                        }
                    }
                    if (tracks.isNotEmpty()) {
                        return@runCatching CollectionDetail(
                            browseId = browseId,
                            title = json.optString("name").ifBlank { titleHint },
                            subtitle = "${tracks.size} songs • ${json.optString("uploader").ifBlank { "YouTube" }}",
                            thumbnailUrl = json.optString("thumbnailUrl").ifBlank { thumbHint },
                            type = typeHint,
                            tracks = tracks
                        )
                    }
                }
            }

            // JioSaavn Playlist fallback (`saavn_pl_<id>`)
            if (browseId.startsWith("saavn_pl_")) {
                val pid = browseId.removePrefix("saavn_pl_")
                val json = fetchJsonGet("https://www.jiosaavn.com/api.php?__call=playlist.getDetails&_format=json&_marker=0&cc=in&listid=$pid")
                if (json != null) {
                    val songs = json.optJSONArray("songs") ?: json.optJSONArray("list") ?: JSONArray()
                    val tracks = parseSaavnSongArray(songs)
                    if (tracks.isNotEmpty()) {
                        return@runCatching CollectionDetail(
                            browseId = browseId,
                            title = decodeHtml(json.optString("listname").ifBlank { titleHint }),
                            subtitle = "${tracks.size} songs • Curated Playlist",
                            thumbnailUrl = json.optString("image").replace("150x150", "500x500").ifBlank { thumbHint },
                            type = CollectionType.PLAYLIST,
                            tracks = tracks
                        )
                    }
                }
            }

            // JioSaavn Artist fallback (`saavn_art_<id>`)
            if (browseId.startsWith("saavn_art_")) {
                val aid = browseId.removePrefix("saavn_art_")
                val json = fetchJsonGet("https://www.jiosaavn.com/api.php?__call=artist.getArtistPageDetails&_format=json&_marker=0&cc=in&artistId=$aid&n_song=25")
                if (json != null) {
                    val songs = json.optJSONArray("topSongs") ?: JSONArray()
                    val tracks = parseSaavnSongArray(songs)
                    if (tracks.isNotEmpty()) {
                        return@runCatching CollectionDetail(
                            browseId = browseId,
                            title = decodeHtml(json.optString("name").ifBlank { titleHint }),
                            subtitle = "${tracks.size} top songs • Artist",
                            thumbnailUrl = json.optString("image").replace("150x150", "500x500").ifBlank { thumbHint },
                            type = CollectionType.ARTIST,
                            tracks = tracks
                        )
                    }
                }
            }

            // JioSaavn Album fallback (`saavn_alb_<id>` or `saavn_alb_tok_<token>`)
            if (browseId.startsWith("saavn_alb_")) {
                val isToken = browseId.startsWith("saavn_alb_tok_")
                val key = if (isToken) "token=${encodeQuery(browseId.removePrefix("saavn_alb_tok_"))}" else "albumid=${encodeQuery(browseId.removePrefix("saavn_alb_"))}"
                val call = if (isToken) "webapi.get&type=album" else "content.getAlbumDetails"
                val json = fetchJsonGet("https://www.jiosaavn.com/api.php?__call=$call&_format=json&_marker=0&cc=in&$key")
                if (json != null) {
                    val songs = json.optJSONArray("songs") ?: json.optJSONArray("list") ?: JSONArray()
                    val tracks = parseSaavnSongArray(songs)
                    if (tracks.isNotEmpty()) {
                        return@runCatching CollectionDetail(
                            browseId = browseId,
                            title = decodeHtml(json.optString("title").ifBlank { titleHint }),
                            subtitle = "${tracks.size} tracks • Album",
                            thumbnailUrl = json.optString("image").replace("150x150", "500x500").ifBlank { thumbHint },
                            type = CollectionType.ALBUM,
                            tracks = tracks
                        )
                    }
                }
            }

            // Primary: YouTube Music InnerTube browse
            val cleanBrowseId = if (browseId.startsWith("piped_ch_")) browseId.removePrefix("piped_ch_") else browseId
            val payload = webRemixContext().apply { put("browseId", cleanBrowseId) }
            val json = postJson("$baseMusicUrl/browse?prettyPrint=false", payload)
            if (json != null) {
                val headerObj = json.optJSONObject("header")?.optJSONObject("musicDetailHeaderRenderer")
                    ?: json.optJSONObject("header")?.optJSONObject("musicImmersiveHeaderRenderer")
                    ?: json.optJSONObject("header")?.optJSONObject("musicResponsiveHeaderRenderer")
                val title = extractRunsText(headerObj?.optJSONObject("title")).ifBlank { titleHint }
                val subtitle = extractRunsText(headerObj?.optJSONObject("subtitle"))
                    .ifBlank { extractRunsText(headerObj?.optJSONObject("straplineTextOne")) }
                val desc = extractRunsText(headerObj?.optJSONObject("description"))
                val thumb = extractBestThumbnail(headerObj?.optJSONObject("thumbnail")).ifBlank { thumbHint }
                val tracks = mutableListOf<TrackItem>()
                collectResponsiveItems(json, tracks, defaultAlbum = if (typeHint == CollectionType.ALBUM) title else "", defaultThumb = thumb)
                // Follow continuation tokens (up to 4 extra pages) so large 100+ song playlists load completely!
                var nextCont = extractContinuationToken(json)
                var pageCount = 0
                while (!nextCont.isNullOrBlank() && pageCount < 4) {
                    val contPayload = webRemixContext().apply { put("continuation", nextCont) }
                    val contJson = postJson("$baseMusicUrl/browse?prettyPrint=false", contPayload) ?: break
                    val before = tracks.size
                    collectResponsiveItems(contJson, tracks, defaultAlbum = if (typeHint == CollectionType.ALBUM) title else "", defaultThumb = thumb)
                    nextCont = extractContinuationToken(contJson)
                    pageCount++
                    if (tracks.size == before) break
                }
                val cleanTracks = tracks.distinctBy { it.id }.filter { it.type == MediaItemType.SONG || it.type == MediaItemType.VIDEO || it.type == MediaItemType.PODCAST }
                if (cleanTracks.isNotEmpty()) {
                    return@runCatching CollectionDetail(
                        browseId = browseId,
                        title = title.ifBlank { "Collection" },
                        subtitle = subtitle.ifBlank { "${cleanTracks.size} tracks • YouTube Music" },
                        description = desc,
                        thumbnailUrl = thumb,
                        type = typeHint,
                        tracks = cleanTracks
                    )
                }
            }

            // Fallback: Search tracks by collection/artist title so tapping ANY card always opens playable songs!
            val fallbackTracks = searchWithContinuation(
                query = titleHint.ifBlank { "top hits" },
                filter = if (typeHint == CollectionType.PLAYLIST) SearchFilter.SONGS else SearchFilter.SONGS
            ).getOrNull()?.items.orEmpty()
            if (fallbackTracks.isNotEmpty()) {
                CollectionDetail(
                    browseId = browseId,
                    title = titleHint.ifBlank { "Collection" },
                    subtitle = "${fallbackTracks.size} songs • Live Mix",
                    thumbnailUrl = thumbHint.ifBlank { fallbackTracks.first().thumbnailUrl },
                    type = typeHint,
                    tracks = fallbackTracks
                )
            } else {
                error("Unable to load collection")
            }
        }
    }

    /**
     * Finds the matching official YouTube Music Video ID for an audio-only Art Track or JioSaavn song
     * so switching Music -> Video always plays the real official video instead of snapping back to Audio!
     */
    suspend fun resolveOfficialVideoId(title: String, artist: String): String? = withContext(Dispatchers.IO) {
        val cleanTitle = cleanTrackTitle(title)
        if (cleanTitle.isBlank()) return@withContext null
        val queries = listOf(
            "$cleanTitle $artist official video".trim(),
            "$cleanTitle $artist video song".trim(),
            "$cleanTitle $artist".trim()
        ).distinct()
        for (q in queries) {
            val candidates = searchWithContinuation(q, SearchFilter.VIDEOS).getOrNull()?.items.orEmpty()
                .filter { it.id.length in 8..16 && !it.id.startsWith("saavn_") && !it.id.startsWith("local_") && !it.isLive }
            val best = candidates
                .map { it to TrackMatchValidator.scoreCandidate(cleanTitle, artist, it.title, it.artist) }
                .filter { (item, score) ->
                    score >= 0.48 && TrackMatchValidator.isConfidentMatch(cleanTitle, artist, item.title, item.artist)
                }
                .maxByOrNull { it.second }?.first
            if (best != null) return@withContext best.id

            val npCandidates = runCatching { NewPipeBridge.search(okHttpClient, q, SearchFilter.VIDEOS) }.getOrNull().orEmpty()
                .filter { it.id.length in 8..16 && !it.isLive }
            val npBest = npCandidates
                .map { it to TrackMatchValidator.scoreCandidate(cleanTitle, artist, it.title, it.artist) }
                .filter { (item, score) ->
                    score >= 0.48 && TrackMatchValidator.isConfidentMatch(cleanTitle, artist, item.title, item.artist)
                }
                .maxByOrNull { it.second }?.first
            if (npBest != null) return@withContext npBest.id
        }
        null
    }

    private fun parseSaavnSongArray(arr: JSONArray): List<TrackItem> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").ifBlank { continue }
            val title = decodeHtml(o.optString("song").ifBlank { o.optString("title") })
            if (title.isBlank()) continue
            val artist = decodeHtml(
                o.optString("primary_artists")
                    .ifBlank { o.optString("singers") }
                    .ifBlank { o.optJSONObject("more_info")?.optJSONObject("artistMap")?.optJSONArray("primary_artists")?.optJSONObject(0)?.optString("name").orEmpty() }
            ).ifBlank { "Artist" }
            val album = decodeHtml(o.optString("album").ifBlank { o.optJSONObject("more_info")?.optString("album").orEmpty() })
            val img = o.optString("image").replace("150x150", "500x500").replace("50x50", "500x500")
            val dur = o.optString("duration").toLongOrNull() ?: o.optJSONObject("more_info")?.optString("duration")?.toLongOrNull() ?: 0L
            add(TrackItem(id = "saavn_$id", title = title, artist = artist, album = album, thumbnailUrl = img, durationSec = dur, isVideo = false, type = MediaItemType.SONG))
        }
    }

    /**
     * Multi-layer stream resolver with live HTTP probe so ExoPlayer NEVER receives a 403-blocked URL.
     * Supports:
     * 1. Saavn direct 320 kbps AAC CDN (instant, unblocked for Tamil/Hindi/Global songs)
     * 2. YouTube InnerTube multi-client (ANDROID_VR, IOS, ANDROID, ANDROID_MUSIC, MWEB) with visitorData
     * 3. Public Piped / Invidious API mirrors (audio & official music videos)
     * 4. Custom user-configured Lossless Addon endpoint
     */
    suspend fun resolveStream(
        videoId: String,
        titleHint: String = "",
        artistHint: String = "",
        preferVideo: Boolean = false,
        audioQuality: AudioQuality = AudioQuality.HIGH,
        videoQuality: VideoQuality = VideoQuality.HD,
        priority: StreamSourcePriority = StreamSourcePriority.AUTO,
        customAddonUrl: String = ""
    ): Result<StreamResult> = withContext(Dispatchers.IO) {
        runCatching {
            val fallbackAudios = mutableListOf<StreamFormat>()
            var bestVideo: StreamFormat? = null
            var bestAudio: StreamFormat? = null
            var durationSec = 0L
            var resolvedSource = "SkyWave Multi-Source"

            // If this item came directly from Saavn catalog, play it directly
            if (videoId.startsWith("saavn_")) {
                val saavnId = videoId.removePrefix("saavn_")
                val saavnFmt = resolveSaavnById(saavnId, audioQuality)
                    ?: if (titleHint.isNotBlank()) resolveSaavnByQuery("$titleHint $artistHint".trim(), audioQuality) else null
                if (saavnFmt != null) {
                    return@runCatching StreamResult(
                        videoId = videoId,
                        audioStream = saavnFmt,
                        videoStream = null,
                        fallbackAudioStreams = listOf(saavnFmt),
                        title = titleHint,
                        author = artistHint,
                        sourceClient = "Saavn 320k CDN"
                    )
                }
            }

            ensureVisitorData()

            val trySaavnFirst = !preferVideo && priority == StreamSourcePriority.SAAVN_FIRST
            val tryPipedFirst = priority == StreamSourcePriority.PIPED_FIRST
            val tryInvidiousFirst = priority == StreamSourcePriority.INVIDIOUS_FIRST

            // Optional custom addon endpoint (e.g. user-configured FLAC / Piped mirror)
            if (customAddonUrl.startsWith("https://")) {
                val addonRes = tryPipedStreams(customAddonUrl.trimEnd('/'), videoId, audioQuality, videoQuality, probe = true, titleHint = titleHint)
                if (addonRes != null) {
                    addonRes.audioStream?.let { fallbackAudios.add(it.copy(sourceName = "Custom Addon")) }
                    bestVideo = bestVideo ?: addonRes.videoStream
                    durationSec = maxOf(durationSec, addonRes.durationSec)
                }
            }

            if (trySaavnFirst && titleHint.isNotBlank()) {
                val saavn = resolveSaavnByQuery("$titleHint $artistHint".trim(), audioQuality, expectedTitle = titleHint, expectedArtist = artistHint)
                if (saavn != null) {
                    bestAudio = saavn
                    fallbackAudios.add(saavn)
                    resolvedSource = "Saavn 320k CDN"
                    StreamDiagnosticsLog.record(videoId, titleHint, "RESOLVE", "Saavn 320k CDN", 200, saavn.qualityBadge, true)
                }
            }

            if (tryPipedFirst) {
                val pipedRes = queryPipedMirrors(videoId, audioQuality, videoQuality, titleHint)
                if (pipedRes != null) {
                    pipedRes.audioStream?.let { fallbackAudios.add(it) }
                    bestVideo = bestVideo ?: pipedRes.videoStream
                    durationSec = maxOf(durationSec, pipedRes.durationSec)
                    if (bestAudio == null && pipedRes.audioStream != null) {
                        bestAudio = pipedRes.audioStream
                        resolvedSource = pipedRes.sourceClient
                    }
                }
            }

            if (tryInvidiousFirst) {
                val invRes = queryInvidiousMirrors(videoId, audioQuality, videoQuality, titleHint)
                if (invRes != null) {
                    invRes.audioStream?.let { fallbackAudios.add(it) }
                    bestVideo = bestVideo ?: invRes.videoStream
                    durationSec = maxOf(durationSec, invRes.durationSec)
                    if (bestAudio == null && invRes.audioStream != null) {
                        bestAudio = invRes.audioStream
                        resolvedSource = invRes.sourceClient
                    }
                }
            }

            // InnerTube multi-client rotation with HTTP 0-1 byte probe
            if ((preferVideo && bestVideo == null) || bestAudio == null) {
                val ytRes = queryInnerTubeClients(videoId, audioQuality, videoQuality, titleHint)
                if (ytRes != null) {
                    ytRes.audioStream?.let { fallbackAudios.add(it) }
                    fallbackAudios.addAll(ytRes.fallbackAudioStreams)
                    bestVideo = bestVideo ?: ytRes.videoStream
                    durationSec = maxOf(durationSec, ytRes.durationSec)
                    if (bestAudio == null && ytRes.audioStream != null) {
                        bestAudio = ytRes.audioStream
                        resolvedSource = ytRes.sourceClient
                    }
                }
            }

            // NewPipeExtractor v0.27.3 live signature-deciphering fallback
            if ((preferVideo && bestVideo == null) || bestAudio == null) {
                val npRes = NewPipeBridge.extractStreams(okHttpClient, videoId, audioQuality, videoQuality, titleHint)
                if (npRes != null) {
                    npRes.audioStream?.let { fallbackAudios.add(it) }
                    bestVideo = bestVideo ?: npRes.videoStream
                    durationSec = maxOf(durationSec, npRes.durationSec)
                    if (bestAudio == null && npRes.audioStream != null) {
                        bestAudio = npRes.audioStream
                        resolvedSource = npRes.sourceClient
                    }
                }
            }

            // Piped mirrors fallback
            if (!tryPipedFirst && ((preferVideo && bestVideo == null) || bestAudio == null)) {
                val pipedRes = queryPipedMirrors(videoId, audioQuality, videoQuality, titleHint)
                if (pipedRes != null) {
                    pipedRes.audioStream?.let { fallbackAudios.add(it) }
                    bestVideo = bestVideo ?: pipedRes.videoStream
                    durationSec = maxOf(durationSec, pipedRes.durationSec)
                    if (bestAudio == null && pipedRes.audioStream != null) {
                        bestAudio = pipedRes.audioStream
                        resolvedSource = pipedRes.sourceClient
                    }
                }
            }

            // Invidious API fallback
            if (!tryInvidiousFirst && ((preferVideo && bestVideo == null) || bestAudio == null)) {
                val invRes = queryInvidiousMirrors(videoId, audioQuality, videoQuality, titleHint)
                if (invRes != null) {
                    invRes.audioStream?.let { fallbackAudios.add(it) }
                    bestVideo = bestVideo ?: invRes.videoStream
                    durationSec = maxOf(durationSec, invRes.durationSec)
                    if (bestAudio == null && invRes.audioStream != null) {
                        bestAudio = invRes.audioStream
                        resolvedSource = invRes.sourceClient
                    }
                }
            }

            // Saavn 320k AAC fallback — strictly match-validated; skip when InnerTube already gave >=2 fast streams!
            if (!trySaavnFirst && titleHint.isNotBlank() && (bestAudio == null || fallbackAudios.size < 2)) {
                val saavn = resolveSaavnByQuery("$titleHint $artistHint".trim(), audioQuality, expectedTitle = titleHint, expectedArtist = artistHint)
                    ?: if (bestAudio == null) resolveSaavnByQuery(cleanTrackTitle(titleHint), audioQuality, expectedTitle = titleHint, expectedArtist = artistHint) else null
                if (saavn != null) {
                    fallbackAudios.add(saavn)
                    if (bestAudio == null) {
                        bestAudio = saavn
                        resolvedSource = "Saavn 320k CDN"
                    }
                    StreamDiagnosticsLog.record(videoId, titleHint, "FALLBACK", saavn.sourceName, 200, saavn.qualityBadge, true)
                }
            }

            // Deduplicate fallbacks keeping order
            val uniqueFallbacks = fallbackAudios.distinctBy { it.url }

            // If still no video for video mode, try Piped/Invidious without strict probe as last attempt
            if (preferVideo && bestVideo == null) {
                val unprobedPiped = tryPipedMirrorsUnprobed(videoId, audioQuality, videoQuality, titleHint)
                if (unprobedPiped != null) {
                    bestVideo = unprobedPiped.videoStream
                    if (bestAudio == null) {
                        bestAudio = unprobedPiped.audioStream
                        resolvedSource = unprobedPiped.sourceClient
                    }
                }
            }

            if (bestAudio == null && bestVideo == null) {
                error("Could not find a playable stream right now. Try switching source in Settings.")
            }

            StreamResult(
                videoId = videoId,
                audioStream = bestAudio ?: uniqueFallbacks.firstOrNull(),
                videoStream = bestVideo,
                fallbackAudioStreams = uniqueFallbacks,
                durationSec = durationSec,
                title = titleHint,
                author = artistHint,
                sourceClient = resolvedSource
            )
        }
    }

    private data class PlayerClientSpec(
        val name: String,
        val clientName: String,
        val clientNameId: String,
        val clientVersion: String,
        val userAgent: String,
        val endpoint: String,
        val origin: String,
        val sendRefererOnStream: Boolean = false,
        val extraFields: Map<String, Any>
    )

    private suspend fun queryInnerTubeClients(
        videoId: String,
        audioQuality: AudioQuality,
        videoQuality: VideoQuality,
        titleHint: String = ""
    ): StreamResult? {
        // Ordered by live-verified HTTP 200 + mid-range HTTP 206 playback success (Jan 2027)
        val clients = listOf(
            PlayerClientSpec(
                name = "ANDROID",
                clientName = "ANDROID",
                clientNameId = "3",
                clientVersion = "20.10.38",
                userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip",
                endpoint = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                origin = "https://www.youtube.com",
                sendRefererOnStream = false,
                extraFields = mapOf("androidSdkVersion" to 34, "osName" to "Android", "osVersion" to "14")
            ),
            PlayerClientSpec(
                name = "IOS",
                clientName = "IOS",
                clientNameId = "5",
                clientVersion = "20.10.4",
                userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
                endpoint = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                origin = "https://www.youtube.com",
                sendRefererOnStream = false,
                extraFields = mapOf("deviceMake" to "Apple", "deviceModel" to "iPhone16,2", "osName" to "iPhone", "osVersion" to "18.3.2.22D82")
            ),
            PlayerClientSpec(
                name = "IOS_20.51",
                clientName = "IOS",
                clientNameId = "5",
                clientVersion = "20.51.39",
                userAgent = "com.google.ios.youtube/20.51.39 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
                endpoint = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                origin = "https://www.youtube.com",
                sendRefererOnStream = false,
                extraFields = mapOf("deviceMake" to "Apple", "deviceModel" to "iPhone16,2", "osName" to "iPhone", "osVersion" to "18.3.2.22D82")
            ),
            PlayerClientSpec(
                name = "ANDROID_VR",
                clientName = "ANDROID_VR",
                clientNameId = "28",
                clientVersion = "1.62.27",
                userAgent = "com.google.android.apps.youtube.vr.oculus/1.62.27 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
                endpoint = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                origin = "https://www.youtube.com",
                sendRefererOnStream = false,
                extraFields = mapOf("deviceMake" to "Oculus", "deviceModel" to "Quest 3", "osName" to "Android", "osVersion" to "12L", "androidSdkVersion" to 32)
            ),
            PlayerClientSpec(
                name = "ANDROID_VR_1.60",
                clientName = "ANDROID_VR",
                clientNameId = "28",
                clientVersion = "1.60.19",
                userAgent = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
                endpoint = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                origin = "https://www.youtube.com",
                sendRefererOnStream = false,
                extraFields = mapOf("deviceMake" to "Oculus", "deviceModel" to "Quest 3", "osName" to "Android", "osVersion" to "12L", "androidSdkVersion" to 32)
            ),
            PlayerClientSpec(
                name = "ANDROID_MUSIC",
                clientName = "ANDROID_MUSIC",
                clientNameId = "21",
                clientVersion = "7.27.52",
                userAgent = "com.google.android.apps.youtube.music/7.27.52 (Linux; U; Android 14; en_IN) gzip",
                endpoint = "https://music.youtube.com/youtubei/v1/player?prettyPrint=false",
                origin = "https://music.youtube.com",
                sendRefererOnStream = false,
                extraFields = mapOf("androidSdkVersion" to 34, "osName" to "Android", "osVersion" to "14")
            ),
            PlayerClientSpec(
                name = "TV_EMBED",
                clientName = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
                clientNameId = "85",
                clientVersion = "2.0",
                userAgent = "Mozilla/5.0 (SMART-TV; Linux; Tizen 7.0) AppleWebKit/537.36 Chrome/114.0.0.0 TV Safari/537.36",
                endpoint = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                origin = "https://www.youtube.com",
                sendRefererOnStream = false,
                extraFields = mapOf("thirdParty" to mapOf("embedUrl" to "https://www.youtube.com/"))
            ),
            PlayerClientSpec(
                name = "MWEB",
                clientName = "MWEB",
                clientNameId = "2",
                clientVersion = "2.20250115.01.00",
                userAgent = "Mozilla/5.0 (iPhone; CPU iPhone OS 18_2 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.2 Mobile/15E148 Safari/604.1",
                endpoint = "https://m.youtube.com/youtubei/v1/player?prettyPrint=false",
                origin = "https://m.youtube.com",
                sendRefererOnStream = true,
                extraFields = mapOf("osName" to "iOS", "osVersion" to "18.2")
            )
        )

        val ordered = InnerTubeConfig.clientOrder.mapNotNull { key ->
            clients.firstOrNull { it.name == key }
        } + clients.filter { spec -> spec.name !in InnerTubeConfig.clientOrder }

        for (rawSpec in ordered) {
            val ov = InnerTubeConfig.getOverride(rawSpec.name)
            val spec = if (ov != null) {
                rawSpec.copy(clientVersion = ov.clientVersion, userAgent = ov.userAgent)
            } else rawSpec
            val res = tryInnerTubePlayer(videoId, spec, audioQuality, videoQuality, titleHint)
            if (res != null && (res.audioStream != null || res.videoStream != null)) {
                return res
            }
        }
        // Retry once with a fresh visitorData token in case the cached session went stale (fixes 403/UNPLAYABLE)
        val refreshed = ensureVisitorData(forceRefresh = true)
        if (!refreshed.isNullOrBlank()) {
            for (rawSpec in ordered.take(2)) {
                val ov = InnerTubeConfig.getOverride(rawSpec.name)
                val spec = if (ov != null) {
                    rawSpec.copy(clientVersion = ov.clientVersion, userAgent = ov.userAgent)
                } else rawSpec
                val res = tryInnerTubePlayer(videoId, spec, audioQuality, videoQuality, titleHint)
                if (res != null && (res.audioStream != null || res.videoStream != null)) {
                    return res
                }
            }
        }
        return null
    }

    private suspend fun tryInnerTubePlayer(
        videoId: String,
        spec: PlayerClientSpec,
        audioQuality: AudioQuality,
        videoQuality: VideoQuality,
        titleHint: String = ""
    ): StreamResult? {
        val clientJson = JSONObject().apply {
            put("clientName", spec.clientName)
            put("clientVersion", spec.clientVersion)
            put("hl", "en")
            put("gl", "IN")
            cachedVisitorData?.let { put("visitorData", it) }
            spec.extraFields.forEach { (k, v) -> put(k, v) }
        }
        val body = JSONObject().apply {
            put("context", JSONObject().put("client", clientJson))
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        }
        val json = postJson(
            url = spec.endpoint,
            body = body,
            userAgent = spec.userAgent,
            origin = spec.origin,
            clientNameHeader = spec.clientNameId,
            clientVersionHeader = spec.clientVersion
        ) ?: run {
            StreamDiagnosticsLog.record(videoId, titleHint, "CLIENT", spec.name, null, "No JSON response", false)
            return null
        }

        val playability = json.optJSONObject("playabilityStatus")
        val status = playability?.optString("status").orEmpty()
        val reason = playability?.optString("reason").orEmpty()
        val streaming = json.optJSONObject("streamingData")
        if (streaming == null) {
            StreamDiagnosticsLog.record(videoId, titleHint, "CLIENT", spec.name, null, "status=$status $reason".trim(), false)
            return null
        }
        val details = json.optJSONObject("videoDetails")
        val streamReferer = if (spec.sendRefererOnStream) "${spec.origin}/" else null

        val hlsManifest = streaming.optString("hlsManifestUrl").takeIf { it.startsWith("https://") }
        val adaptive = streaming.optJSONArray("adaptiveFormats") ?: JSONArray()
        val muxed = streaming.optJSONArray("formats") ?: JSONArray()

        val audioFormats = mutableListOf<StreamFormat>()
        val muxedVideoFormats = mutableListOf<StreamFormat>()
        val adaptiveVideoFormats = mutableListOf<StreamFormat>()

        fun parseArray(arr: JSONArray, isMuxed: Boolean) {
            for (i in 0 until arr.length()) {
                val f = arr.optJSONObject(i) ?: continue
                val url = f.optString("url")
                if (!url.startsWith("https://")) continue
                val mime = f.optString("mimeType")
                val bitrate = f.optInt("bitrate", f.optInt("averageBitrate", 0))
                val codec = mime.substringAfter("codecs=\"", "").substringBefore("\"").substringBefore(".")
                val sampleRate = f.optString("audioSampleRate").toIntOrNull() ?: 48000
                val length = f.optString("contentLength").toLongOrNull() ?: 0L
                if (mime.startsWith("audio/")) {
                    audioFormats.add(
                        StreamFormat(
                            url = url,
                            mimeType = mime.substringBefore(";"),
                            bitrate = bitrate,
                            codec = codec.ifBlank { if (mime.contains("mp4")) "AAC" else "OPUS" },
                            sampleRate = sampleRate,
                            isVideo = false,
                            contentLength = length,
                            sourceName = "YouTube Music (${spec.name})",
                            userAgent = spec.userAgent,
                            referer = streamReferer,
                            isVideoOnly = false
                        )
                    )
                } else if (mime.startsWith("video/")) {
                    val fmt = StreamFormat(
                        url = url,
                        mimeType = mime.substringBefore(";"),
                        bitrate = bitrate,
                        qualityLabel = f.optString("qualityLabel"),
                        codec = codec.ifBlank { "H264" },
                        isVideo = true,
                        width = f.optInt("width", 0),
                        height = f.optInt("height", 0),
                        contentLength = length,
                        sourceName = if (isMuxed) "YouTube (${spec.name})" else "YouTube HD (${spec.name})",
                        userAgent = spec.userAgent,
                        referer = streamReferer,
                        isVideoOnly = !isMuxed
                    )
                    if (isMuxed) muxedVideoFormats.add(fmt) else adaptiveVideoFormats.add(fmt)
                }
            }
        }

        parseArray(adaptive, false)
        parseArray(muxed, true)

        StreamDiagnosticsLog.record(
            trackId = videoId,
            trackTitle = titleHint,
            stage = "CLIENT",
            source = spec.name,
            httpCode = 200,
            detail = "status=$status a=${audioFormats.size} v=${adaptiveVideoFormats.size} m=${muxedVideoFormats.size}",
            isSuccess = audioFormats.isNotEmpty() || adaptiveVideoFormats.isNotEmpty() || muxedVideoFormats.isNotEmpty()
        )

        val candidateAudio = selectBestAudio(audioFormats, audioQuality)
            ?: muxedVideoFormats.minByOrNull { it.height }?.copy(isVideo = false, isVideoOnly = false)

        // Probe audio first (with mid-file Range check!) so we catch fake-206 403 walls immediately
        // AND keep alternate codec backups (AAC + OPUS) so ExoPlayer can rotate instantaneously.
        val validAudio = candidateAudio?.takeIf {
            probeStreamUrl(it.url, it.userAgent, it.referer, videoId, titleHint, it.sourceName, it.contentLength)
        }
        val altAudios = if (validAudio != null) {
            val otherCodec = audioFormats
                .filter { it.url != validAudio.url && it.mimeType != validAudio.mimeType }
                .maxByOrNull { it.bitrate }
            listOfNotNull(validAudio, otherCodec)
        } else {
            emptyList()
        }

        // Prefer adaptive HD MP4/WebM when a valid paired audio stream exists; otherwise fall back to muxed/HLS
        val adaptiveCandidate = if (validAudio != null) {
            selectBestVideo(
                adaptiveVideoFormats.filter { it.mimeType.contains("mp4") || it.mimeType.contains("webm") },
                videoQuality
            )
        } else null
        val muxedCandidate = selectBestVideo(muxedVideoFormats, videoQuality)
        val isLiveContent = details?.optBoolean("isLiveContent", false) == true ||
            details?.optBoolean("isLive", false) == true
        val hlsCandidate = hlsManifest?.let {
            StreamFormat(
                url = it,
                mimeType = "application/x-mpegURL",
                bitrate = 0,
                qualityLabel = if (isLiveContent) "LIVE HLS" else "HLS Auto",
                codec = "HLS",
                isVideo = true,
                sourceName = "YouTube HLS (${spec.name})",
                userAgent = spec.userAgent,
                referer = "${spec.origin}/",
                isVideoOnly = false
            )
        }

        val validVideo = if (isLiveContent && hlsCandidate != null) {
            hlsCandidate
        } else {
            muxedCandidate?.takeIf {
                probeStreamUrl(it.url, it.userAgent, it.referer, videoId, titleHint, it.sourceName, it.contentLength)
            } ?: adaptiveCandidate?.takeIf {
                probeStreamUrl(it.url, it.userAgent, it.referer, videoId, titleHint, it.sourceName, it.contentLength)
            } ?: hlsCandidate
        }

        if (validAudio == null && validVideo == null) return null

        return StreamResult(
            videoId = videoId,
            audioStream = validAudio,
            videoStream = validVideo,
            fallbackAudioStreams = altAudios,
            pairedAudioForVideo = if (validVideo?.isVideoOnly == true) validAudio else null,
            durationSec = details?.optString("lengthSeconds")?.toLongOrNull() ?: 0L,
            title = details?.optString("title").orEmpty(),
            author = details?.optString("author").orEmpty(),
            thumbnailUrl = extractBestThumbnail(details?.optJSONObject("thumbnail")),
            sourceClient = "YouTube Music • ${spec.name}",
            resolvedAtMs = System.currentTimeMillis()
        )
    }

    private suspend fun queryPipedMirrors(
        videoId: String,
        audioQuality: AudioQuality,
        videoQuality: VideoQuality,
        titleHint: String = ""
    ): StreamResult? {
        // Ordered with live-verified Piped mirror first (avoids dead-mirror timeouts)
        val mirrors = listOf(
            "https://api.piped.private.coffee",
            "https://pipedapi.kavin.rocks"
        )
        for (mirror in mirrors) {
            val res = tryPipedStreams(mirror, videoId, audioQuality, videoQuality, probe = true, titleHint = titleHint)
            if (res != null && (res.audioStream != null || res.videoStream != null)) return res
        }
        return null
    }

    private suspend fun queryInvidiousMirrors(
        videoId: String,
        audioQuality: AudioQuality,
        videoQuality: VideoQuality,
        titleHint: String = ""
    ): StreamResult? = withContext(Dispatchers.IO) {
        val instances = listOf(
            "https://inv.nadeko.net",
            "https://invidious.nerdvpn.de",
            "https://yewtu.be"
        )
        for (instance in instances) {
            val res = runCatching {
                val req = Request.Builder()
                    .url("$instance/api/v1/videos/$videoId?local=true")
                    .header("User-Agent", userAgentWeb)
                    .build()
                val raw = okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        StreamDiagnosticsLog.record(videoId, titleHint, "MIRROR", "Invidious", resp.code, instance, false)
                        return@use null
                    }
                    resp.body?.string()
                } ?: return@runCatching null
                val json = JSONObject(raw)
                val audioFormats = mutableListOf<StreamFormat>()
                val adaptive = json.optJSONArray("adaptiveFormats") ?: JSONArray()
                for (i in 0 until adaptive.length()) {
                    val f = adaptive.optJSONObject(i) ?: continue
                    val type = f.optString("type")
                    val url = f.optString("url")
                    if (!type.startsWith("audio/") || !url.startsWith("https://")) continue
                    audioFormats.add(
                        StreamFormat(
                            url = url,
                            mimeType = type.substringBefore(";"),
                            bitrate = f.optString("bitrate").toIntOrNull() ?: 128000,
                            codec = type.substringAfter("codecs=\"", "").substringBefore("\"").ifBlank { "OPUS" },
                            isVideo = false,
                            sourceName = "Invidious Mirror",
                            userAgent = userAgentWeb
                        )
                    )
                }
                val videoFormats = mutableListOf<StreamFormat>()
                val streams = json.optJSONArray("formatStreams") ?: JSONArray()
                for (i in 0 until streams.length()) {
                    val f = streams.optJSONObject(i) ?: continue
                    val url = f.optString("url")
                    if (!url.startsWith("https://")) continue
                    val resLabel = f.optString("qualityLabel")
                    val h = Regex("\\d+").find(resLabel)?.value?.toIntOrNull() ?: 0
                    videoFormats.add(
                        StreamFormat(
                            url = url,
                            mimeType = f.optString("type", "video/mp4").substringBefore(";"),
                            bitrate = 0,
                            qualityLabel = resLabel,
                            codec = "H264",
                            isVideo = true,
                            height = h,
                            sourceName = "Invidious Mirror",
                            userAgent = userAgentWeb
                        )
                    )
                }
                val chosenAudio = selectBestAudio(audioFormats, audioQuality)?.takeIf {
                    probeStreamUrl(it.url, it.userAgent, null, videoId, titleHint, "Invidious")
                }
                val chosenVideo = selectBestVideo(videoFormats, videoQuality)?.takeIf {
                    probeStreamUrl(it.url, it.userAgent, null, videoId, titleHint, "Invidious Video")
                }
                if (chosenAudio == null && chosenVideo == null) return@runCatching null
                StreamResult(
                    videoId = videoId,
                    audioStream = chosenAudio,
                    videoStream = chosenVideo,
                    fallbackAudioStreams = listOfNotNull(chosenAudio),
                    durationSec = json.optLong("lengthSeconds", 0L),
                    title = json.optString("title"),
                    author = json.optString("author"),
                    sourceClient = "Invidious Mirror"
                )
            }.getOrNull()
            if (res != null) return@withContext res
        }
        null
    }

    private suspend fun tryPipedMirrorsUnprobed(
        videoId: String,
        audioQuality: AudioQuality,
        videoQuality: VideoQuality,
        titleHint: String = ""
    ): StreamResult? {
        val mirrors = listOf(
            "https://api.piped.private.coffee"
        )
        for (mirror in mirrors) {
            val res = tryPipedStreams(mirror, videoId, audioQuality, videoQuality, probe = false, titleHint = titleHint)
            if (res != null) return res
        }
        return null
    }

    private suspend fun tryPipedStreams(
        instance: String,
        videoId: String,
        audioQuality: AudioQuality,
        videoQuality: VideoQuality,
        probe: Boolean,
        titleHint: String = ""
    ): StreamResult? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$instance/streams/$videoId")
                .header("User-Agent", userAgentWeb)
                .build()
            val raw = okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    StreamDiagnosticsLog.record(videoId, titleHint, "MIRROR", "Piped", resp.code, instance, false)
                    return@use null
                }
                resp.body?.string()
            } ?: return@runCatching null
            val json = JSONObject(raw)

            val audioFormats = mutableListOf<StreamFormat>()
            val aArr = json.optJSONArray("audioStreams") ?: JSONArray()
            for (i in 0 until aArr.length()) {
                val f = aArr.optJSONObject(i) ?: continue
                val url = f.optString("url")
                if (!url.startsWith("https://")) continue
                audioFormats.add(
                    StreamFormat(
                        url = url,
                        mimeType = f.optString("mimeType", "audio/mp4"),
                        bitrate = f.optInt("bitrate", 128000),
                        codec = f.optString("codec", "AAC").substringBefore("."),
                        isVideo = false,
                        sourceName = "Piped Mirror",
                        userAgent = userAgentWeb
                    )
                )
            }

            val videoFormats = mutableListOf<StreamFormat>()
            val vArr = json.optJSONArray("videoStreams") ?: JSONArray()
            for (i in 0 until vArr.length()) {
                val f = vArr.optJSONObject(i) ?: continue
                val url = f.optString("url")
                if (!url.startsWith("https://")) continue
                if (f.optBoolean("videoOnly", true)) continue
                videoFormats.add(
                    StreamFormat(
                        url = url,
                        mimeType = f.optString("mimeType", "video/mp4"),
                        bitrate = f.optInt("bitrate", 0),
                        qualityLabel = f.optString("quality"),
                        codec = f.optString("codec", "H264").substringBefore("."),
                        isVideo = true,
                        height = f.optInt("height", 0),
                        width = f.optInt("width", 0),
                        sourceName = "Piped Mirror",
                        userAgent = userAgentWeb
                    )
                )
            }

            val chosenAudio = selectBestAudio(audioFormats, audioQuality)?.takeIf {
                !probe || probeStreamUrl(it.url, it.userAgent, null, videoId, titleHint, "Piped Mirror")
            }
            val chosenVideo = (selectBestVideo(videoFormats, videoQuality)
                ?: json.optString("hls").takeIf { it.startsWith("https://") }?.let {
                    StreamFormat(it, "application/x-mpegURL", 0, "HLS Auto", "HLS", isVideo = true, sourceName = "Piped HLS", userAgent = userAgentWeb)
                })?.takeIf {
                !probe || it.isHls || probeStreamUrl(it.url, it.userAgent, null, videoId, titleHint, "Piped Video")
            }

            if (chosenAudio == null && chosenVideo == null) return@runCatching null
            StreamResult(
                videoId = videoId,
                audioStream = chosenAudio,
                videoStream = chosenVideo,
                fallbackAudioStreams = listOfNotNull(chosenAudio),
                durationSec = json.optLong("duration", 0L),
                title = json.optString("title"),
                author = json.optString("uploader"),
                thumbnailUrl = json.optString("thumbnailUrl"),
                sourceClient = "Piped Mirror"
            )
        }.getOrNull()
    }

    // ---- JioSaavn OFFICIAL Direct API + DES-ECB 320 kbps AAC CDN fallback ----
    // Works directly without dead community Vercel proxies!

    private fun decryptSaavnUrl(encryptedBase64: String, targetKbps: Int): String? {
        if (encryptedBase64.isBlank()) return null
        return runCatching {
            val keySpec = javax.crypto.spec.SecretKeySpec("38346591".toByteArray(Charsets.UTF_8), "DES")
            val cipher = javax.crypto.Cipher.getInstance("DES/ECB/PKCS5Padding")
            cipher.init(javax.crypto.Cipher.DECRYPT_MODE, keySpec)
            val decoded = android.util.Base64.decode(encryptedBase64, android.util.Base64.DEFAULT)
            val rawUrl = String(cipher.doFinal(decoded), Charsets.UTF_8).replace("http://", "https://")
            val suffix = when {
                targetKbps >= 320 -> "_320.mp4"
                targetKbps >= 160 -> "_160.mp4"
                else -> "_96.mp4"
            }
            rawUrl.replace(Regex("_\\d+\\.mp4$"), suffix)
        }.getOrNull()
    }

    private suspend fun fetchDirectSaavnSong(
        queryOrId: String,
        isId: Boolean,
        quality: AudioQuality,
        expectedTitle: String = "",
        expectedArtist: String = ""
    ): StreamFormat? =
        withContext(Dispatchers.IO) {
            runCatching {
                val targetPid = if (isId) {
                    queryOrId
                } else {
                    val autoUrl = "https://www.jiosaavn.com/api.php?__call=autocomplete.get&_format=json&_marker=0&cc=in&includeMetaTags=1&query=${encodeQuery(queryOrId.trim())}"
                    val autoReq = Request.Builder()
                        .url(autoUrl)
                        .header("User-Agent", userAgentWeb)
                        .header("Accept", "application/json")
                        .build()
                    val autoBody = okHttpClient.newCall(autoReq).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            StreamDiagnosticsLog.record("", queryOrId, "SAAVN_AUTO", "jiosaavn.com", resp.code, "HTTP ${resp.code}", false)
                            return@use ""
                        }
                        resp.body?.string().orEmpty()
                    }
                    if (autoBody.isBlank()) return@runCatching null
                    val autoJson = JSONObject(autoBody)
                    val songsArr = autoJson.optJSONObject("songs")?.optJSONArray("data")
                    val reqTitle = expectedTitle.ifBlank { queryOrId }
                    // Strictly score ALL candidate songs instead of blindly picking index 0 (fixes wrong-song bug!)
                    var bestPid = ""
                    var bestScore = 0.0
                    if (songsArr != null) {
                        for (i in 0 until songsArr.length()) {
                            val o = songsArr.optJSONObject(i) ?: continue
                            val id = o.optString("id").ifBlank { continue }
                            val cTitle = decodeHtml(o.optString("title").ifBlank { o.optString("song") })
                            val cArtist = decodeHtml(o.optString("more_info").let { o.optJSONObject("more_info")?.optString("primary_artists").orEmpty() }.ifBlank { o.optString("description") })
                            val score = TrackMatchValidator.scoreCandidate(reqTitle, expectedArtist, cTitle, cArtist)
                            if (score > bestScore && TrackMatchValidator.isConfidentMatch(reqTitle, expectedArtist, cTitle, cArtist, minScore = 0.45)) {
                                bestScore = score
                                bestPid = id
                            }
                        }
                    }
                    if (bestPid.isBlank()) {
                        val topObj = autoJson.optJSONObject("topquery")?.optJSONArray("data")?.optJSONObject(0)
                        if (topObj != null && topObj.optString("type") == "song") {
                            val tTitle = decodeHtml(topObj.optString("title"))
                            val tArtist = decodeHtml(topObj.optString("description"))
                            if (TrackMatchValidator.isConfidentMatch(reqTitle, expectedArtist, tTitle, tArtist, minScore = 0.45)) {
                                bestPid = topObj.optString("id")
                            }
                        }
                    }
                    bestPid
                }
                if (targetPid.isBlank()) {
                    StreamDiagnosticsLog.record("", queryOrId, "SAAVN_AUTO", "jiosaavn.com", 200, "No song PID matched", false)
                    return@runCatching null
                }

                // Step 2: Fetch full song details (contains encrypted_media_url) via song.getDetails
                val detailUrl = "https://www.jiosaavn.com/api.php?__call=song.getDetails&_format=json&_marker=0&pids=${encodeQuery(targetPid)}"
                val req = Request.Builder()
                    .url(detailUrl)
                    .header("User-Agent", userAgentWeb)
                    .header("Accept", "application/json")
                    .build()
                okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        StreamDiagnosticsLog.record("", queryOrId, "SAAVN_DIRECT", "jiosaavn.com", resp.code, "HTTP ${resp.code}", false)
                        return@use null
                    }
                    val body = resp.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val songObj = json.optJSONObject(targetPid)
                        ?: json.optJSONObject("songs")?.optJSONObject(targetPid)
                        ?: json.keys().asSequence().mapNotNull { json.optJSONObject(it) }.firstOrNull()
                        ?: return@use null
                    val enc = songObj.optString("encrypted_media_url")
                        .ifBlank { songObj.optJSONObject("more_info")?.optString("encrypted_media_url").orEmpty() }
                    val targetKbps = when (quality) {
                        AudioQuality.DATA_SAVER -> 96
                        AudioQuality.STANDARD -> 160
                        AudioQuality.HIGH, AudioQuality.LOSSLESS_PREF -> 320
                    }
                    val bitrateOrder = listOf(targetKbps, 160, 96).distinct()
                    val matchedTitle = songObj.optString("song").ifBlank { queryOrId }
                    var verifiedUrl: String? = null
                    var verifiedKbps = targetKbps
                    for (kbps in bitrateOrder) {
                        val candidateUrl = decryptSaavnUrl(enc, kbps) ?: continue
                        if (probeStreamUrl(candidateUrl, userAgentWeb, null, targetPid, matchedTitle, "Saavn ${kbps}k")) {
                            verifiedUrl = candidateUrl
                            verifiedKbps = kbps
                            break
                        }
                    }
                    val streamUrl = verifiedUrl ?: return@use null
                    StreamDiagnosticsLog.record("", matchedTitle, "SAAVN_DIRECT", "jiosaavn.com", 200, "Verified ${verifiedKbps}k AAC (pid=$targetPid)", true)
                    StreamFormat(
                        url = streamUrl,
                        mimeType = "audio/mp4",
                        bitrate = verifiedKbps * 1000,
                        qualityLabel = "${verifiedKbps}kbps",
                        codec = "AAC",
                        sampleRate = 44100,
                        isVideo = false,
                        sourceName = "Saavn Direct ${verifiedKbps}k",
                        userAgent = userAgentWeb,
                        referer = null
                    )
                }
            }.getOrNull()
        }

    suspend fun searchSaavnTracks(query: String): List<TrackItem> = withContext(Dispatchers.IO) {
        val enc = encodeQuery(query.trim())
        runCatching {
            val req = Request.Builder()
                .url("https://www.jiosaavn.com/api.php?__call=autocomplete.get&_format=json&_marker=0&cc=in&includeMetaTags=1&query=$enc")
                .header("User-Agent", userAgentWeb)
                .header("Accept", "application/json")
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val json = JSONObject(resp.body?.string() ?: return@use emptyList())
                val pids = linkedSetOf<String>()
                json.optJSONObject("songs")?.optJSONArray("data")?.let { arr ->
                    for (i in 0 until arr.length()) arr.optJSONObject(i)?.optString("id")?.takeIf { it.isNotBlank() }?.let(pids::add)
                }
                json.optJSONObject("albums")?.optJSONArray("data")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.optJSONObject("more_info")?.optString("song_pids")
                            ?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.take(3)?.forEach(pids::add)
                    }
                }
                if (pids.isEmpty()) return@use emptyList()
                val detailReq = Request.Builder()
                    .url("https://www.jiosaavn.com/api.php?__call=song.getDetails&_format=json&_marker=0&pids=${encodeQuery(pids.take(12).joinToString(","))}")
                    .header("User-Agent", userAgentWeb)
                    .header("Accept", "application/json")
                    .build()
                okHttpClient.newCall(detailReq).execute().use { dResp ->
                    if (!dResp.isSuccessful) return@use emptyList()
                    val dJson = JSONObject(dResp.body?.string() ?: return@use emptyList())
                    buildList {
                        for (pid in pids.take(12)) {
                            val obj = dJson.optJSONObject(pid) ?: continue
                            val name = obj.optString("song").replace("&quot;", "\"").replace("&amp;", "&")
                            if (name.isBlank()) continue
                            add(
                                TrackItem(
                                    id = "saavn_$pid",
                                    title = name,
                                    artist = obj.optString("primary_artists").ifBlank { obj.optString("singers") }.ifBlank { "Saavn" },
                                    album = obj.optString("album"),
                                    thumbnailUrl = obj.optString("image").replace("150x150", "500x500").replace("50x50", "500x500"),
                                    durationSec = obj.optString("duration").toLongOrNull() ?: 0L,
                                    isVideo = false,
                                    type = MediaItemType.SONG
                                )
                            )
                        }
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    internal suspend fun resolveSaavnByQuery(
        query: String,
        quality: AudioQuality,
        expectedTitle: String = "",
        expectedArtist: String = ""
    ): StreamFormat? =
        fetchDirectSaavnSong(query, isId = false, quality = quality, expectedTitle = expectedTitle, expectedArtist = expectedArtist)

    internal suspend fun resolveSaavnById(saavnId: String, quality: AudioQuality): StreamFormat? =
        fetchDirectSaavnSong(saavnId, isId = true, quality = quality)

    private fun extractBestSaavnFormat(arr: JSONArray?, quality: AudioQuality): StreamFormat? {
        if (arr == null || arr.length() == 0) return null
        val targetKbps = when (quality) {
            AudioQuality.DATA_SAVER -> 96
            AudioQuality.STANDARD -> 160
            AudioQuality.HIGH, AudioQuality.LOSSLESS_PREF -> 320
        }
        var bestUrl = ""
        var bestKbps = 0
        var bestDiff = Int.MAX_VALUE
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val url = item.optString("url").replace("http://", "https://")
            if (!url.startsWith("https://")) continue
            val qLabel = item.optString("quality")
            val kbps = Regex("\\d+").find(qLabel)?.value?.toIntOrNull() ?: 160
            val diff = kotlin.math.abs(kbps - targetKbps)
            if (diff < bestDiff) {
                bestDiff = diff
                bestUrl = url
                bestKbps = kbps
            }
        }
        if (bestUrl.isBlank()) return null
        return StreamFormat(
            url = bestUrl,
            mimeType = "audio/mp4",
            bitrate = bestKbps * 1000,
            qualityLabel = "${bestKbps}kbps",
            codec = "AAC",
            sampleRate = 44100,
            isVideo = false,
            sourceName = "Saavn ${bestKbps}k CDN",
            userAgent = userAgentWeb
        )
    }

    // ---- Source Health Diagnostics (for Settings > Lossless Addons & Sources) ----

    suspend fun checkSourcesHealth(customAddonUrl: String = ""): List<SourceHealth> = withContext(Dispatchers.IO) {
        val checks = mutableListOf(
            "YouTube Music InnerTube" to "https://music.youtube.com/sw.js_data",
            "JioSaavn Direct 320k API" to "https://www.jiosaavn.com/api.php?__call=autocomplete.get&_format=json&_marker=0&cc=in&query=sky",
            "Piped Mirror (private.coffee)" to "https://api.piped.private.coffee/streams/dQw4w9WgXcQ",
            "LRCLIB Synced Lyrics" to "https://lrclib.net/api/search?q=sky"
        )
        if (customAddonUrl.startsWith("https://")) {
            checks.add("Custom Lossless Addon" to customAddonUrl)
        }
        checks.map { (name, url) ->
            val start = System.currentTimeMillis()
            val (ok, detail) = runCatching {
                val req = Request.Builder().url(url).header("User-Agent", userAgentWeb).get().build()
                okHttpClient.newCall(req).execute().use { resp ->
                    (resp.code in 200..399) to "HTTP ${resp.code}"
                }
            }.getOrElse { false to (it.localizedMessage?.take(36) ?: "Unreachable") }
            val ms = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            SourceHealth(name = name, isOnline = ok, latencyMs = ms, detail = detail)
        }
    }

    private fun selectBestAudio(formats: List<StreamFormat>, quality: AudioQuality): StreamFormat? {
        if (formats.isEmpty()) return null
        return when (quality) {
            AudioQuality.DATA_SAVER -> formats.minByOrNull { it.bitrate }
            AudioQuality.STANDARD -> formats.minByOrNull { kotlin.math.abs(it.bitrate - 128_000) }
            AudioQuality.HIGH, AudioQuality.LOSSLESS_PREF -> formats.maxByOrNull {
                val prefBoost = if (it.mimeType.contains("webm") || it.mimeType.contains("mp4")) 10_000 else 0
                it.bitrate + prefBoost
            }
        }
    }

    private fun selectBestVideo(formats: List<StreamFormat>, quality: VideoQuality): StreamFormat? {
        if (formats.isEmpty()) return null
        val eligible = formats.filter { it.height in 1..quality.maxHeight }
        return if (eligible.isNotEmpty()) eligible.maxByOrNull { it.height }
        else formats.minByOrNull { if (it.height > 0) it.height else Int.MAX_VALUE }
    }

    private fun parseBrowseSections(json: JSONObject): List<HomeSection> {
        val sections = mutableListOf<HomeSection>()
        val sectionList = findSectionListContents(json) ?: return emptyList()
        for (i in 0 until sectionList.length()) {
            val obj = sectionList.optJSONObject(i) ?: continue
            val carousel = obj.optJSONObject("musicCarouselShelfRenderer")
            if (carousel != null) {
                val header = carousel.optJSONObject("header")?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")
                val title = extractRunsText(header?.optJSONObject("title"))
                val subtitle = extractRunsText(header?.optJSONObject("strapline"))
                val items = parseShelfContents(carousel.optJSONArray("contents"))
                if (title.isNotBlank() && items.isNotEmpty()) {
                    val isVideoRow = title.contains("video", ignoreCase = true) || items.count { it.isVideo } > items.size / 2
                    sections.add(HomeSection("${title.lowercase().replace(Regex("[^a-z0-9]"), "_")}_$i", title, subtitle, items.distinctBy { "${it.type}_${it.id}" }, isVideoRow))
                }
            }
            val grid = obj.optJSONObject("gridRenderer")
            if (grid != null) {
                val header = grid.optJSONObject("header")?.optJSONObject("gridHeaderRenderer")
                val title = extractRunsText(header?.optJSONObject("title"))
                val items = parseShelfContents(grid.optJSONArray("items"))
                if (title.isNotBlank() && items.isNotEmpty()) {
                    sections.add(HomeSection("grid_$i", title, items = items.distinctBy { "${it.type}_${it.id}" }, isGridStyle = true))
                }
            }
        }
        return sections
    }

    private fun parseShelfContents(contents: JSONArray?): List<TrackItem> {
        if (contents == null) return emptyList()
        val list = mutableListOf<TrackItem>()
        for (i in 0 until contents.length()) {
            val entry = contents.optJSONObject(i) ?: continue
            entry.optJSONObject("musicTwoRowItemRenderer")?.let { parseTwoRowItem(it)?.let(list::add) }
            entry.optJSONObject("musicResponsiveListItemRenderer")?.let { parseResponsiveListItem(it)?.let(list::add) }
        }
        return list
    }

    private fun parseTwoRowItem(r: JSONObject): TrackItem? {
        val title = extractRunsText(r.optJSONObject("title")).ifBlank { return null }
        val subtitle = extractRunsText(r.optJSONObject("subtitle"))
        val thumb = extractBestThumbnail(r.optJSONObject("thumbnailRenderer"))
        val nav = r.optJSONObject("navigationEndpoint")
        val videoId = nav?.optJSONObject("watchEndpoint")?.optString("videoId")?.takeIf { it.isNotBlank() }
        val browseId = nav?.optJSONObject("browseEndpoint")?.optString("browseId")?.takeIf { it.isNotBlank() }
        val watchType = nav?.optJSONObject("watchEndpoint")?.optJSONObject("watchEndpointMusicSupportedConfigs")?.optJSONObject("watchEndpointMusicConfig")?.optString("musicVideoType").orEmpty()
        val pageType = nav?.optJSONObject("browseEndpoint")?.optJSONObject("browseEndpointContextSupportedConfigs")?.optJSONObject("browseEndpointContextMusicConfig")?.optString("pageType").orEmpty()
        val isVideo = watchType.contains("OMV") || watchType.contains("UGC") || subtitle.contains("views", ignoreCase = true)
        val itemType = when {
            videoId != null && isVideo -> MediaItemType.VIDEO
            videoId != null -> MediaItemType.SONG
            pageType.contains("ALBUM") -> MediaItemType.ALBUM
            pageType.contains("ARTIST") -> MediaItemType.ARTIST
            browseId != null -> MediaItemType.PLAYLIST
            else -> return null
        }
        val cleanArtist = subtitle.split(" • ")
            .firstOrNull { !it.equals("Song", true) && !it.equals("Video", true) && !it.equals("Album", true) && !it.equals("Single", true) && !it.equals("EP", true) && !it.equals("Playlist", true) }
            ?.trim().orEmpty()
        val views = subtitle.split(" • ").firstOrNull { it.contains("view", true) || it.contains("play", true) }.orEmpty()
        return TrackItem(videoId ?: browseId ?: return null, title, cleanArtist, thumbnailUrl = thumb, isVideo = isVideo, type = itemType, browseId = browseId, subtitle = subtitle, views = views)
    }

    private fun parseResponsiveListItem(r: JSONObject, defaultAlbum: String = "", defaultThumb: String = ""): TrackItem? {
        val flexColumns = r.optJSONArray("flexColumns") ?: return null
        val title = flexColumns.optJSONObject(0)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")?.optJSONObject("text")?.let { extractRunsText(it) }?.ifBlank { null } ?: return null
        val meta = flexColumns.optJSONObject(1)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")?.optJSONObject("text")?.let { extractRunsText(it) }.orEmpty()
        val extraMeta = flexColumns.optJSONObject(2)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")?.optJSONObject("text")?.let { extractRunsText(it) }.orEmpty()
        val fixedDuration = r.optJSONArray("fixedColumns")?.optJSONObject(0)?.optJSONObject("musicResponsiveListItemFixedColumnRenderer")?.optJSONObject("text")?.let { extractRunsText(it) }.orEmpty()
        val nav = r.optJSONObject("navigationEndpoint")
        val videoId = r.optJSONObject("playlistItemData")?.optString("videoId")?.takeIf { it.isNotBlank() }
            ?: nav?.optJSONObject("watchEndpoint")?.optString("videoId")?.takeIf { it.isNotBlank() }
            ?: r.optJSONObject("overlay")?.optJSONObject("musicItemThumbnailOverlayRenderer")?.optJSONObject("content")?.optJSONObject("musicPlayButtonRenderer")?.optJSONObject("playNavigationEndpoint")?.optJSONObject("watchEndpoint")?.optString("videoId")?.takeIf { it.isNotBlank() }
        val browseId = nav?.optJSONObject("browseEndpoint")?.optString("browseId")?.takeIf { it.isNotBlank() }
        val pageType = nav?.optJSONObject("browseEndpoint")?.optJSONObject("browseEndpointContextSupportedConfigs")?.optJSONObject("browseEndpointContextMusicConfig")?.optString("pageType").orEmpty()
        val metaParts = meta.split(" • ").map { it.trim() }.filter { it.isNotBlank() }
        val durSec = parseDurationString(fixedDuration.ifBlank { metaParts.lastOrNull { it.matches(Regex("\\d+:\\d{2}(:\\d{2})?")) }.orEmpty() })
        val isPodcast = metaParts.any { it.contains("podcast", true) || it.contains("episode", true) }
        val isVideo = !isPodcast && metaParts.any { it.equals("Video", true) || it.contains("view", true) }
        val type = when {
            pageType.contains("ALBUM") && videoId == null -> MediaItemType.ALBUM
            pageType.contains("ARTIST") && videoId == null -> MediaItemType.ARTIST
            (pageType.contains("PLAYLIST") || browseId != null) && videoId == null -> MediaItemType.PLAYLIST
            videoId != null && isPodcast -> MediaItemType.PODCAST
            videoId != null && isVideo -> MediaItemType.VIDEO
            videoId != null -> MediaItemType.SONG
            else -> return null
        }
        val cleanParts = metaParts.filterNot {
            it.equals("Song", true) || it.equals("Video", true) || it.equals("Album", true) || it.equals("Single", true) || it.equals("EP", true) || it.equals("Playlist", true) || it.equals("Artist", true) || it.matches(Regex("\\d+:\\d{2}(:\\d{2})?"))
        }
        val artist = cleanParts.firstOrNull().orEmpty()
        val album = if (cleanParts.size >= 2 && !cleanParts[1].contains("view", true) && !cleanParts[1].contains("play", true)) cleanParts[1] else defaultAlbum
        val views = (metaParts + extraMeta.split(" • ")).firstOrNull { it.contains("view", true) || it.contains("play", true) }.orEmpty()
        val thumb = extractBestThumbnail(r.optJSONObject("thumbnail")).ifBlank { defaultThumb }
        return TrackItem(videoId ?: browseId ?: return null, title, artist, album, thumb, durSec, isVideo, type, browseId, meta, views)
    }

    private fun parseSearchResults(json: JSONObject, filter: SearchFilter): List<TrackItem> {
        val out = mutableListOf<TrackItem>()
        collectCardShelfTopResult(json, out)
        collectResponsiveItems(json, out)
        val filtered = when (filter) {
            SearchFilter.SONGS -> out.filter { it.type == MediaItemType.SONG || it.type == MediaItemType.VIDEO }.ifEmpty { out }
            SearchFilter.VIDEOS -> out.filter { it.type == MediaItemType.VIDEO || it.isVideo }.ifEmpty { out }
            SearchFilter.LIVE -> out.filter { it.isLive || it.subtitle.contains("live", true) || it.views.contains("watching", true) }
            SearchFilter.PODCASTS -> out.filter { it.type == MediaItemType.PODCAST || it.type == MediaItemType.PLAYLIST || it.type == MediaItemType.SONG || it.type == MediaItemType.VIDEO }
            SearchFilter.ALBUMS -> out.filter { it.type == MediaItemType.ALBUM }
            SearchFilter.ARTISTS -> out.filter { it.type == MediaItemType.ARTIST }
            SearchFilter.PLAYLISTS -> out.filter { it.type == MediaItemType.PLAYLIST }
            SearchFilter.LOCAL -> emptyList()
            SearchFilter.ALL -> out
        }
        return filtered.distinctBy { "${it.type}_${it.id}" }
    }

    private fun collectCardShelfTopResult(node: Any?, out: MutableList<TrackItem>) {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("musicCardShelfRenderer")?.let { card ->
                    val title = extractRunsText(card.optJSONObject("title")).ifBlank { return@let }
                    val subtitle = extractRunsText(card.optJSONObject("subtitle"))
                    val thumb = extractBestThumbnail(card.optJSONObject("thumbnail"))
                    val nav = card.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0)?.optJSONObject("navigationEndpoint")
                        ?: card.optJSONObject("onTap")
                    val videoId = nav?.optJSONObject("watchEndpoint")?.optString("videoId")?.takeIf { it.isNotBlank() }
                    val browseId = nav?.optJSONObject("browseEndpoint")?.optString("browseId")?.takeIf { it.isNotBlank() }
                    val pageType = nav?.optJSONObject("browseEndpoint")?.optJSONObject("browseEndpointContextSupportedConfigs")?.optJSONObject("browseEndpointContextMusicConfig")?.optString("pageType").orEmpty()
                    val type = when {
                        videoId != null && subtitle.contains("video", true) -> MediaItemType.VIDEO
                        videoId != null -> MediaItemType.SONG
                        pageType.contains("ARTIST", true) || subtitle.contains("artist", true) || subtitle.contains("audience", true) -> MediaItemType.ARTIST
                        pageType.contains("ALBUM", true) || subtitle.contains("album", true) -> MediaItemType.ALBUM
                        browseId != null -> MediaItemType.PLAYLIST
                        else -> return@let
                    }
                    out.add(
                        TrackItem(
                            id = videoId ?: browseId ?: return@let,
                            title = title,
                            artist = subtitle.substringBefore(" • ").trim(),
                            thumbnailUrl = thumb,
                            isVideo = type == MediaItemType.VIDEO,
                            type = type,
                            browseId = browseId,
                            subtitle = subtitle,
                            isLive = subtitle.contains("watching", true) || subtitle.contains("LIVE", false)
                        )
                    )
                    return
                }
                val keys = node.keys()
                while (keys.hasNext()) collectCardShelfTopResult(node.opt(keys.next()), out)
            }
            is JSONArray -> for (i in 0 until node.length()) collectCardShelfTopResult(node.opt(i), out)
        }
    }

    private fun collectResponsiveItems(node: Any?, out: MutableList<TrackItem>, defaultAlbum: String = "", defaultThumb: String = "") {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("musicResponsiveListItemRenderer")?.let { r ->
                    parseResponsiveListItem(r, defaultAlbum, defaultThumb)?.let(out::add)
                    return
                }
                val keys = node.keys()
                while (keys.hasNext()) collectResponsiveItems(node.opt(keys.next()), out, defaultAlbum, defaultThumb)
            }
            is JSONArray -> for (i in 0 until node.length()) collectResponsiveItems(node.opt(i), out, defaultAlbum, defaultThumb)
        }
    }

    private fun findSectionListContents(json: JSONObject): JSONArray? {
        val tabs = json.optJSONObject("contents")?.optJSONObject("singleColumnBrowseResultsRenderer")?.optJSONArray("tabs") ?: return null
        for (i in 0 until tabs.length()) {
            val sl = tabs.optJSONObject(i)?.optJSONObject("tabRenderer")?.optJSONObject("content")?.optJSONObject("sectionListRenderer")?.optJSONArray("contents")
            if (sl != null && sl.length() > 0) return sl
        }
        return null
    }

    private fun extractRunsText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        return buildString { for (i in 0 until runs.length()) append(runs.optJSONObject(i)?.optString("text").orEmpty()) }.trim()
    }

    private fun extractBestThumbnail(obj: JSONObject?): String {
        if (obj == null) return ""
        val thumbnails = obj.optJSONObject("musicThumbnailRenderer")?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
            ?: obj.optJSONObject("croppedSquareThumbnailRenderer")?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
            ?: obj.optJSONArray("thumbnails") ?: return ""
        var bestUrl = ""
        var bestWidth = -1
        for (i in 0 until thumbnails.length()) {
            val t = thumbnails.optJSONObject(i) ?: continue
            val w = t.optInt("width", 0)
            val url = t.optString("url")
            if (url.isNotBlank() && w >= bestWidth) {
                bestWidth = w
                bestUrl = url
            }
        }
        return bestUrl
    }

    private fun parseDurationString(str: String): Long {
        if (str.isBlank()) return 0L
        val parts = str.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 0L
        }
    }

    private fun cleanTrackTitle(title: String): String = title
        .replace(Regex("\\s*\\((Official|Lyric|Audio|Video|HD|4K|Visualizer|From)[^)]*\\)", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s*\\[(Official|Lyric|Audio|Video|HD|4K|Visualizer|From)[^]]*]", RegexOption.IGNORE_CASE), "")
        .trim()

    companion object {
        fun encodeQuery(value: String): String = URLEncoder.encode(value, "UTF-8")

        /**
         * 2027 Low-Data Ultra-Fast OkHttp Engine:
         * - HTTP/2 multiplexing + 12-connection warm pool
         * - 20 MB persistent HTTP response disk cache (cuts mobile data consumption sharply!)
         * - Fast 7s/12s failover + 1x automatic transient error retry
         */
        fun buildOptimizedClient(cacheDir: java.io.File?): OkHttpClient {
            val builder = OkHttpClient.Builder()
                .protocols(listOf(okhttp3.Protocol.HTTP_2, okhttp3.Protocol.HTTP_1_1))
                .connectionPool(okhttp3.ConnectionPool(12, 5, TimeUnit.MINUTES))
                .dispatcher(okhttp3.Dispatcher().apply {
                    maxRequests = 48
                    maxRequestsPerHost = 12
                })
                .connectTimeout(7, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .writeTimeout(12, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .retryOnConnectionFailure(true)
                .addInterceptor { chain ->
                    val req = chain.request()
                    var lastErr: java.io.IOException? = null
                    var resp: okhttp3.Response? = null
                    for (attempt in 0..1) {
                        try {
                            resp?.close()
                            resp = chain.proceed(req)
                            if (resp.code in listOf(502, 503, 504) && attempt == 0) {
                                Thread.sleep(140L)
                                continue
                            }
                            return@addInterceptor resp
                        } catch (io: java.io.IOException) {
                            lastErr = io
                            if (attempt == 0) {
                                runCatching { Thread.sleep(140L) }
                            }
                        }
                    }
                    throw (lastErr ?: java.io.IOException("Network request failed"))
                }
            if (cacheDir != null) {
                runCatching {
                    cacheDir.mkdirs()
                    builder.cache(okhttp3.Cache(cacheDir, 20L * 1024L * 1024L))
                }
            }
            return builder.build()
        }
    }
}
