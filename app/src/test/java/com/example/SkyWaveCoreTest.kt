package com.example

import com.example.data.remote.SupabaseClient
import com.example.model.EqBandMode
import com.example.model.EqPreset
import com.example.model.EqPresetCodec
import com.example.model.SearchFilter
import com.example.model.StreamFormat
import com.example.model.formatDuration
import com.example.model.upgradeThumbnailUrl
import com.example.playback.AudioEffectsController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Real JVM unit tests verifying SkyWave v4.3.0 Ultimate 2027 audio DSP math,
 * EQ preset serialization, band modes, URL normalization, formatting & input validation.
 */
class SkyWaveCoreTest {

    @Test
    fun stereoBalanceGains_centerLeftRight() {
        val (cl, cr) = AudioEffectsController.computeStereoGains(0f)
        assertEquals(1f, cl, 0.0001f)
        assertEquals(1f, cr, 0.0001f)

        val (ll, lr) = AudioEffectsController.computeStereoGains(-1f)
        assertEquals(1f, ll, 0.0001f)
        assertEquals(0f, lr, 0.0001f)

        val (rl, rr) = AudioEffectsController.computeStereoGains(1f)
        assertEquals(0f, rl, 0.0001f)
        assertEquals(1f, rr, 0.0001f)

        val (hl, hr) = AudioEffectsController.computeStereoGains(0.5f)
        assertEquals(0.5f, hl, 0.0001f)
        assertEquals(1f, hr, 0.0001f)
    }

    @Test
    fun trebleShelfOffset_appliesOnlyToHighBands() {
        assertEquals(0f, AudioEffectsController.effectiveTrebleOffsetDb(60f, 1f), 0.001f)
        assertEquals(0f, AudioEffectsController.effectiveTrebleOffsetDb(1000f, 1f), 0.001f)
        assertTrue(AudioEffectsController.effectiveTrebleOffsetDb(4000f, 1f) > 3f)
        assertEquals(6f, AudioEffectsController.effectiveTrebleOffsetDb(12000f, 1f), 0.001f)
        assertEquals(-6f, AudioEffectsController.effectiveTrebleOffsetDb(12000f, -1f), 0.001f)
    }

    @Test
    fun interpolateDbForFreq_mapsLogClosestBand() {
        val bands = List(15) { it.toFloat() - 7f } // -7 .. +7
        assertEquals(-7f, AudioEffectsController.interpolateDbForFreq(25f, bands), 0.001f)
        assertEquals(1f, AudioEffectsController.interpolateDbForFreq(1000f, bands), 0.001f)
        assertEquals(7f, AudioEffectsController.interpolateDbForFreq(16000f, bands), 0.001f)
    }

    @Test
    fun eqBandModes_exposeExactExpectedCounts() {
        assertEquals(5, EqBandMode.BAND_5.indices.size)
        assertEquals(10, EqBandMode.BAND_10.indices.size)
        assertEquals(15, EqBandMode.BAND_15.indices.size)
        EqBandMode.entries.forEach { mode ->
            assertTrue(mode.indices.all { it in 0 until 15 })
        }
    }

    @Test
    fun eqPresetCodec_roundTripsCustomPresets() {
        val sample = listOf(
            EqPreset("c1", "Warm Night", "Custom", List(15) { (it % 4).toFloat() }, 0.4f, 0.2f),
            EqPreset("c2", "Studio Vocal", "Custom", List(15) { -1f }, 0.1f, 0.5f)
        )
        val encoded = EqPresetCodec.encode(sample)
        val decoded = EqPresetCodec.decode(encoded)
        assertEquals(2, decoded.size)
        assertEquals("Warm Night", decoded[0].name)
        assertEquals(15, decoded[0].bands15.size)
        assertEquals(0.4f, decoded[0].bassBoost, 0.001f)
        assertEquals("Studio Vocal", decoded[1].name)
        assertEquals(0.5f, decoded[1].virtualizer, 0.001f)
    }

    @Test
    fun supabaseEmailValidation_rejectsMalformed() {
        assertTrue(SupabaseClient.isValidEmail("hari@skywave.app"))
        assertFalse(SupabaseClient.isValidEmail("not-an-email"))
        assertFalse(SupabaseClient.isValidEmail("a@b"))
        assertFalse(SupabaseClient.isValidEmail("@skywave.app"))
        assertFalse(SupabaseClient.isValidEmail("hari@skywave."))
    }

    @Test
    fun upgradeThumbnailUrl_enforcesHttpsAndHighRes() {
        val upgraded = upgradeThumbnailUrl("http://lh3.googleusercontent.com/abc=w60-h60-l90-rj")
        assertTrue(upgraded.startsWith("https://"))
        assertTrue(upgraded.contains("w544-h544"))
    }

    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("3:05", formatDuration(185))
        assertEquals("1:02:09", formatDuration(3729))
    }

    @Test
    fun streamFormatQualityBadge_reportsCodecAndBitrate() {
        val audio = StreamFormat(url = "https://example.com/a.m4a", mimeType = "audio/mp4", bitrate = 320_000, codec = "aac")
        assertEquals("AAC • 320 kbps", audio.qualityBadge)
        val video = StreamFormat(url = "https://example.com/v.mp4", mimeType = "video/mp4", bitrate = 1_500_000, qualityLabel = "720p", codec = "avc1", isVideo = true)
        assertEquals("720p • AVC1", video.qualityBadge)
    }

    @Test
    fun searchFilter_containsAllCoreDiscoveryTabs() {
        val labels = SearchFilter.entries.map { it.label }
        assertTrue(labels.containsAll(listOf("All", "Songs", "Videos", "Live", "Podcasts", "Artists", "Albums", "Playlists", "Local")))
    }

    @Test
    fun streamResolver_localBypassDetectsAllLocalSchemes() {
        assertTrue(com.example.data.remote.StreamResolver.isLocalMediaUri("content://media/external/audio/12"))
        assertTrue(com.example.data.remote.StreamResolver.isLocalMediaUri("file:///storage/emulated/0/Music/song.mp3"))
        assertTrue(com.example.data.remote.StreamResolver.isLocalMediaUri("/storage/emulated/0/Music/song.m4a"))
        assertTrue(com.example.data.remote.StreamResolver.isLocalMediaUri(null, "local_42"))
        assertFalse(com.example.data.remote.StreamResolver.isLocalMediaUri("https://youtube.com/watch?v=abc", "abc"))
    }

    @Test
    fun streamResolver_ordersFallbackFormatsCorrectly() {
        val aacMed = StreamFormat("https://e/aac128", "audio/mp4", 128_000, codec = "mp4a")
        val aacHigh = StreamFormat("https://e/aac256", "audio/mp4", 256_000, codec = "aac")
        val opus = StreamFormat("https://e/opus", "audio/webm", 160_000, codec = "opus")
        val hls = StreamFormat("https://e/stream.m3u8", "application/x-mpegURL", 192_000, codec = "hls")
        val ordered = com.example.data.remote.StreamResolver.orderFallbackFormats(listOf(hls, aacMed, aacHigh, opus))
        assertEquals("https://e/opus", ordered[0].url)
        assertEquals("https://e/aac256", ordered[1].url)
        assertEquals("https://e/aac128", ordered[2].url)
        assertEquals("https://e/stream.m3u8", ordered[3].url)
    }

    @Test
    fun trackMatchValidator_preventsWrongSongMismatch() {
        assertTrue(
            com.example.data.remote.TrackMatchValidator.isConfidentMatch(
                requestedTitle = "Naa Ready (From \"Leo\")",
                requestedArtist = "Anirudh Ravichander",
                candidateTitle = "Naa Ready - Leo",
                candidateArtist = "Anirudh Ravichander, Thalapathy Vijay",
                requestedDurationSec = 248L,
                candidateDurationSec = 249L
            )
        )
        assertFalse(
            com.example.data.remote.TrackMatchValidator.isConfidentMatch(
                requestedTitle = "Tu Hi Haqeeqat",
                requestedArtist = "Javed Ali",
                candidateTitle = "Arabic Kuthu",
                candidateArtist = "Anirudh Ravichander"
            )
        )
        assertFalse(
            com.example.data.remote.TrackMatchValidator.isConfidentMatch(
                requestedTitle = "Kesariya",
                requestedArtist = "Arijit Singh",
                candidateTitle = "Tum Hi Ho",
                candidateArtist = "Arijit Singh"
            )
        )
    }

    @Test
    fun auddClient_ignoresMalformedJsonSafely() {
        assertEquals(null, com.example.data.remote.AudDClient.parseAudDResponse(""))
        assertEquals(null, com.example.data.remote.AudDClient.parseAudDResponse("not-json"))
    }

    @Test
    fun cloudSync_deduplicatesPlaylistKeysAndMergesPlayCounts() {
        assertEquals(
            "src:PL123",
            com.example.data.CloudSyncManager.normalizePlaylistKey("My Copy", "PL123")
        )
        assertEquals(
            "name:tamil hits",
            com.example.data.CloudSyncManager.normalizePlaylistKey("  Tamil Hits  ", null)
        )
        assertEquals(12, com.example.data.CloudSyncManager.mergeHistoryPlayCount(5, 12))
        assertEquals(9, com.example.data.CloudSyncManager.mergeHistoryPlayCount(9, 3))
        assertEquals(0, com.example.data.CloudSyncManager.mergeHistoryPlayCount(-1, 0))
    }

    @Test
    fun cloudSync_payloadHashDetectsChangesAndUnauthorized() {
        val h1 = com.example.data.CloudSyncManager.computePayloadHash("{\"a\":1}", "data:image/jpeg;base64,AAA")
        val h2 = com.example.data.CloudSyncManager.computePayloadHash("{\"a\":1}", "data:image/jpeg;base64,AAA")
        val h3 = com.example.data.CloudSyncManager.computePayloadHash("{\"a\":2}", "data:image/jpeg;base64,AAA")
        assertEquals(h1, h2)
        assertTrue(h1 != h3)
        assertEquals(64, h1.length)

        assertTrue(com.example.data.CloudSyncManager.isUnauthorizedError(IllegalStateException("HTTP 401")))
        assertTrue(com.example.data.CloudSyncManager.isUnauthorizedError(IllegalStateException("JWT expired")))
        assertFalse(com.example.data.CloudSyncManager.isUnauthorizedError(IllegalStateException("Network timeout")))
    }

    @Test
    fun aiEngine_smartSearchAndRecommendationsWorkAccurately() {
        val vibe = com.example.data.SkyWaveAiEngine.interpretSmartSearch("gym workout tamil")
        assertEquals(com.example.data.AiMoodPreset.WORKOUT, vibe.detectedMood)
        assertEquals("Tamil", vibe.detectedLanguage)
        assertTrue(vibe.badgeText.contains("Beast Workout"))

        val lyric = com.example.data.SkyWaveAiEngine.interpretSmartSearch("lyrics: why this kolaveri di")
        assertTrue(lyric.isLyricsHint)
        assertEquals("AI Lyric Match", lyric.badgeText)

        val relNow = com.example.data.SkyWaveAiEngine.formatRelativeTime(100_000L, 120_000L)
        assertEquals("Just now", relNow)
        assertEquals("5m ago", com.example.data.SkyWaveAiEngine.formatRelativeTime(0L + 1000L, 301_000L))
        assertEquals("2h ago", com.example.data.SkyWaveAiEngine.formatRelativeTime(1000L, 7_201_000L))
    }

    @Test
    fun aiEngine_trackSummaryAndNextUpRanking() {
        val current = com.example.model.TrackItem(id = "t1", title = "Naa Ready", artist = "Anirudh")
        val sameArtist = com.example.model.TrackItem(id = "t2", title = "Hukum", artist = "Anirudh")
        val other = com.example.model.TrackItem(id = "t3", title = "Song X", artist = "Other")
        val ranked = com.example.data.SkyWaveAiEngine.recommendNextUp(
            current = current,
            history = listOf(other, sameArtist, current),
            liked = listOf(sameArtist)
        )
        assertEquals("t2", ranked.first().id)
        assertFalse(ranked.any { it.id == "t1" })

        val summary = com.example.data.SkyWaveAiEngine.summarizeTrack(
            track = current,
            playCount = 4,
            isLiked = true,
            hasSyncedLyrics = true
        )
        assertTrue(summary.contains("Played 4×"))
        assertTrue(summary.contains("Liked"))
        assertTrue(summary.contains("Kollywood"))
        assertTrue(summary.contains("Synced Lyrics"))
    }

    @Test
    fun streamResolver_detectsExpiredSignedGoogleVideoUrls() {
        val nowMs = 1_750_000_000_000L // 1_750_000_000 sec
        val expiredUrl = "https://rr1---sn.googlevideo.com/videoplayback?expire=1750000050&id=abc"
        val freshUrl = "https://rr1---sn.googlevideo.com/videoplayback?expire=1750003600&id=abc"
        val noExpireUrl = "https://aac.saavncdn.com/123/song_320.mp4"
        assertTrue(com.example.data.remote.StreamResolver.isSignedUrlExpired(expiredUrl, nowMs))
        assertFalse(com.example.data.remote.StreamResolver.isSignedUrlExpired(freshUrl, nowMs))
        assertFalse(com.example.data.remote.StreamResolver.isSignedUrlExpired(noExpireUrl, nowMs))
        assertTrue(com.example.data.remote.StreamResolver.isSignedUrlExpired("", nowMs))
    }

    @Test
    fun aiEngine_answerQuestionHandlesTroubleshootingStatsAndMoods() {
        val ctx = com.example.data.SkyWaveAiEngine.AiAppContext(
            currentTrack = com.example.model.TrackItem(id = "s1", title = "Kaamili", artist = "Loka Music"),
            queueCount = 12,
            likedCount = 45,
            playlistCount = 7
        )
        val streamAns = com.example.data.SkyWaveAiEngine.answerQuestion("stream issue buffer 403", ctx)
        assertTrue(streamAns.actions.any { it.type == com.example.data.SkyWaveAiEngine.AiActionType.RELOAD_STREAM })

        val widgetAns = com.example.data.SkyWaveAiEngine.answerQuestion("how do widgets work?", ctx)
        assertTrue(widgetAns.actions.any { it.type == com.example.data.SkyWaveAiEngine.AiActionType.OPEN_WIDGETS })

        val songAns = com.example.data.SkyWaveAiEngine.answerQuestion("what song is playing?", ctx)
        assertTrue(songAns.text.contains("Kaamili"))

        val moodAns = com.example.data.SkyWaveAiEngine.answerQuestion("late night chill vibe", ctx)
        assertTrue(moodAns.actions.any { it.type == com.example.data.SkyWaveAiEngine.AiActionType.GENERATE_MOOD })
    }

    @Test
    fun aiEngine_detectsLanguageAndAutoFixesBugsInSameLanguage() {
        assertEquals(com.example.data.SkyWaveAiEngine.AiReplyLang.TAMIL, com.example.data.SkyWaveAiEngine.detectUserLanguage("என்ன பாட்டு ஓடுது"))
        assertEquals(com.example.data.SkyWaveAiEngine.AiReplyLang.TANGLISH, com.example.data.SkyWaveAiEngine.detectUserLanguage("intha paatu bug sari pannu"))
        assertEquals(com.example.data.SkyWaveAiEngine.AiReplyLang.HINDI, com.example.data.SkyWaveAiEngine.detectUserLanguage("गाना नहीं चल रहा"))
        assertEquals(com.example.data.SkyWaveAiEngine.AiReplyLang.HINGLISH, com.example.data.SkyWaveAiEngine.detectUserLanguage("bhai acha gaana bajao"))
        assertEquals(com.example.data.SkyWaveAiEngine.AiReplyLang.TELUGU, com.example.data.SkyWaveAiEngine.detectUserLanguage("పాట రావడం లేదు"))
        assertEquals(com.example.data.SkyWaveAiEngine.AiReplyLang.MALAYALAM, com.example.data.SkyWaveAiEngine.detectUserLanguage("ഈ പാട്ട് നല്ലതാണ്"))
        assertEquals(com.example.data.SkyWaveAiEngine.AiReplyLang.ENGLISH, com.example.data.SkyWaveAiEngine.detectUserLanguage("play focus music"))

        val taFix = com.example.data.SkyWaveAiEngine.answerQuestion("ஸ்ட்ரீம் எரர் சரி பண்ணு", com.example.data.SkyWaveAiEngine.AiAppContext())
        assertEquals(com.example.data.SkyWaveAiEngine.AiReplyLang.TAMIL, taFix.detectedLang)
        assertTrue(taFix.actions.any { it.type == com.example.data.SkyWaveAiEngine.AiActionType.AUTO_FIX_APP })
    }

    @Test
    fun lastPlaybackStore_roundTripsSavedSessionAccurately() {
        val session = com.example.playback.SavedPlaybackSession(
            track = com.example.model.TrackItem(id = "vid42", title = "Kaamili", artist = "Loka", durationSec = 203L, isVideo = false),
            positionMs = 77_500L,
            mode = com.example.model.PlaybackMode.AUDIO,
            savedAtMs = 1_750_000_000_000L
        )
        val encoded = com.example.playback.LastPlaybackStore.encode(session)
        val decoded = com.example.playback.LastPlaybackStore.decode(encoded)
        assertEquals("vid42", decoded?.track?.id)
        assertEquals("Kaamili", decoded?.track?.title)
        assertEquals(77_500L, decoded?.positionMs)
        assertEquals(com.example.model.PlaybackMode.AUDIO, decoded?.mode)
    }

    @Test
    fun streamHeaderRegistry_neverLeaksStaleRefererWhenMappedNull() {
        val reg = com.example.data.remote.StreamResolver.Companion.HeaderRegistry()
        val ytUrl = "https://rr1---sn-cvh76nek.googlevideo.com/videoplayback?id=abc123&itag=140&expire=1900000000"
        reg.register(ytUrl, "com.google.android.youtube/20.10.38", null)
        // Even with a stale global activeReferer from an earlier HLS/MWEB stream, mapped referer=null MUST stay null!
        val resolved = reg.resolve(ytUrl, "OldUA/1.0", "https://m.youtube.com/")
        assertEquals("com.google.android.youtube/20.10.38", resolved.userAgent)
        assertEquals(null, resolved.referer)
    }

    @Test
    fun streamHeaderRegistry_matchesRedirectedHostByIdAndItagOnly() {
        val reg = com.example.data.remote.StreamResolver.Companion.HeaderRegistry()
        val original = "https://rr1---sn-a.googlevideo.com/videoplayback?id=track1&itag=251"
        val redirected = "https://rr4---sn-b.googlevideo.com/videoplayback?id=track1&itag=251&redirect_counter=1"
        val otherTrack = "https://rr1---sn-a.googlevideo.com/videoplayback?id=track2&itag=140"
        reg.register(original, "AndroidUA/20.10", null)

        val matched = reg.resolve(redirected, "FallbackUA", "https://stale.example/")
        assertEquals("AndroidUA/20.10", matched.userAgent)
        assertEquals(null, matched.referer)

        // Different track sharing same hostname must NOT inherit track1's UA!
        val unmatched = reg.resolve(otherTrack, "FallbackUA", null)
        assertEquals("FallbackUA", unmatched.userAgent)
    }

    @Test
    fun streamResolver_extractHttpStatusCode_distinguishesExactCodes() {
        assertEquals(403, com.example.data.remote.StreamResolver.extractHttpStatusCode(RuntimeException("Response code: 403")))
        assertEquals(404, com.example.data.remote.StreamResolver.extractHttpStatusCode(RuntimeException("nested", java.io.IOException("HTTP 404"))))
        assertEquals(416, com.example.data.remote.StreamResolver.extractHttpStatusCode(RuntimeException("Response code: 416")))
        assertEquals(null, com.example.data.remote.StreamResolver.extractHttpStatusCode(RuntimeException("Socket timeout")))
        assertTrue(com.example.data.remote.StreamResolver.isHttp403(RuntimeException("Response code: 403")))
        assertFalse(com.example.data.remote.StreamResolver.isHttp403(RuntimeException("Decoder init failed")))
    }

    @Test
    fun streamResolver_formatDetailedError_preservesRootCauseChain() {
        val root = java.io.IOException("Response code: 403")
        val outer = IllegalStateException("Source error", root)
        val formatted = com.example.data.remote.StreamResolver.formatDetailedError(outer)
        assertTrue(formatted.contains("IllegalStateException: Source error"))
        assertTrue(formatted.contains("IOException: Response code: 403"))
    }

    @Test
    fun bestPartAnalyzer_neverCrashesOnShortDurations() {
        // Exact crash duration was 30_000ms (max 10000 < min 12000) — sweep edge cases!
        val durations = listOf(0L, 500L, 10_000L, 11_000L, 15_000L, 25_000L, 30_000L, 32_000L, 35_000L, 60_000L, 180_000L)
        for (d in durations) {
            val t = com.example.model.TrackItem(id = "short_$d", title = "Clip $d", artist = "Test", durationSec = d / 1000L)
            val res = com.example.playback.BestPartAnalyzer.analyze(t, lyrics = null, durationMs = d)
            assertTrue("pos=${res.positionMs} must be >= 0 for d=$d", res.positionMs >= 0L)
            if (d > 0L) {
                assertTrue("pos=${res.positionMs} must be <= $d (or default) for d=$d", res.positionMs <= maxOf(d, 180_000L))
            }
        }
    }

    @Test
    fun supabaseAuth_formatsFriendlyErrorsAndParsesEncodedDeepLink() {
        val wrongPw = com.example.data.remote.SupabaseClient.formatAuthErrorMessage(400, """{"error_description":"Invalid login credentials"}""", "Sign-in failed")
        assertTrue(wrongPw.contains("Wrong email or password"))

        val unverified = com.example.data.remote.SupabaseClient.formatAuthErrorMessage(400, """{"msg":"Email not confirmed"}""", "Sign-in failed")
        assertTrue(unverified.contains("verify your email"))

        val rateLim = com.example.data.remote.SupabaseClient.formatAuthErrorMessage(429, "{}", "Sign-in failed")
        assertTrue(rateLim.contains("Too many attempts"))

        val params = com.example.data.remote.SupabaseClient.parseDeepLinkAuthParams(
            encodedFragment = "access_token=abc%2Bdef%3D&refresh_token=r1%26r2",
            encodedQuery = null
        )
        assertEquals("abc+def=", params["access_token"])
        assertEquals("r1&r2", params["refresh_token"])
    }

    @Test
    fun v460Upgrades_contains100UniqueEntriesAcross5Categories() {
        val items = com.example.ui.components.SkyWaveV460Upgrades.ITEMS
        assertEquals(100, items.size)
        assertEquals(100, items.map { it.id }.toSet().size)
        assertEquals(5, com.example.ui.components.SkyWaveV460Upgrades.CATEGORY_NAMES.size)
        assertTrue(items.all { it.title.isNotBlank() && it.desc.isNotBlank() })
    }
}
