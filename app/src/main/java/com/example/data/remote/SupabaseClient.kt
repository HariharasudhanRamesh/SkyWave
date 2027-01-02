package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SupabaseReleaseInfo(
    val versionName: String,
    val versionCode: Int,
    val downloadUrl: String,
    val releaseNotes: String,
    val publishedAt: String,
    val forceUpdate: Boolean = false
)

data class SupabaseGenre(
    val name: String,
    val slug: String,
    val accentColor: String
)

data class SupabaseAuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String
)

data class SupabaseCloudBackup(
    val userId: String,
    val email: String,
    val payloadJson: String,
    val avatarDataUrl: String?,
    val likedCount: Int,
    val playlistsCount: Int,
    val historyCount: Int,
    val recentSearchesCount: Int,
    val appVersion: String,
    val updatedAt: String
)

/**
 * Lightweight, security-hardened REST client for Supabase (PostgREST + GoTrue Auth).
 * Uses OkHttp with HTTPS-only requests and Supabase publishable keys (RLS enforced server-side).
 */
class SupabaseClient(
    val baseUrl: String = BuildConfig.SUPABASE_URL.trimEnd('/'),
    val publishableKey: String = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") && publishableKey.isNotBlank()

    /**
     * Submits user feedback directly into Supabase `public.user_feedback` (RLS insert-only public).
     */
    suspend fun submitUserFeedback(
        category: String,
        rating: Int,
        message: String,
        userEmail: String = "",
        appVersion: String = BuildConfig.VERSION_NAME,
        deviceModel: String = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        val cleanMsg = message.trim()
        if (cleanMsg.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Please enter your feedback message"))
        runCatching {
            val payload = JSONObject().apply {
                put("category", category.ifBlank { "General" })
                put("rating", rating.coerceIn(1, 5))
                put("message", cleanMsg.take(2000))
                if (userEmail.isNotBlank()) put("user_email", userEmail.trim().take(200))
                put("app_version", appVersion)
                put("device_model", deviceModel.take(120))
            }
            val req = baseRequest("$baseUrl/rest/v1/user_feedback")
                .header("Prefer", "return=minimal")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Feedback submit failed (HTTP ${resp.code})")
                Unit
            }
        }
    }

    /**
     * Fetches remote InnerTube client configuration from public.app_config (`key = 'innertube_config'`).
     * Allows updating YouTube client versions, headers, and fallback order without reinstalling the APK.
     */
    suspend fun fetchAppConfigAndApply(): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        runCatching {
            val url = "$baseUrl/rest/v1/app_config?select=value&key=eq.innertube_config&limit=1"
            val req = baseRequest(url)
                .header("Cache-Control", "no-cache")
                .get()
                .build()
            executeWithRetry(req).use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val arr = JSONArray(resp.body?.string().orEmpty())
                val valueObj = arr.optJSONObject(0)?.optJSONObject("value") ?: return@use false
                InnerTubeConfig.applyRemoteJson(valueObj)
                true
            }
        }
    }

    /**
     * Pings Supabase PostgREST to verify database connectivity.
     */
    suspend fun checkHealth(): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        runCatching {
            val req = baseRequest("$baseUrl/rest/v1/genres?select=id&limit=1").get().build()
            executeWithRetry(req).use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                true
            }
        }
    }

    /**
     * Fetches the latest published release metadata from public.app_releases,
     * bypassing stale HTTP caches.
     */
    suspend fun fetchLatestAppRelease(flavor: String = "vivoOrigin"): Result<SupabaseReleaseInfo?> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        runCatching {
            val bust = System.currentTimeMillis()
            val url = "$baseUrl/rest/v1/app_releases?select=version_name,version_code,download_url,apk_url,release_notes,published_at,created_at&flavor=eq.$flavor&is_latest=eq.true&order=version_code.desc&limit=1&_t=$bust"
            val req = baseRequest(url)
                .header("Cache-Control", "no-cache, no-store")
                .header("Pragma", "no-cache")
                .get()
                .build()
            executeWithRetry(req).use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                val arr = JSONArray(body)
                val obj = arr.optJSONObject(0) ?: return@use null
                val rawUrl = obj.optString("apk_url").ifBlank { obj.optString("download_url") }
                val versionCode = obj.optInt("version_code", 0)
                val rawVersionName = obj.optString("version_name")
                val resolvedUrl = rawUrl.ifBlank { BuildConfig.GITHUB_DOWNLOAD_URL }
                SupabaseReleaseInfo(
                    versionName = rawVersionName,
                    versionCode = versionCode,
                    downloadUrl = resolvedUrl,
                    releaseNotes = obj.optString("release_notes"),
                    publishedAt = obj.optString("created_at").ifBlank { obj.optString("published_at") },
                    forceUpdate = obj.optBoolean("is_force_update", false)
                )
            }
        }
    }

    /**
     * Robust dual-source update check: checks Supabase app_releases first,
     * and falls back to the public GitHub Releases API so users always see new updates.
     */
    suspend fun fetchLatestAppReleaseWithFallback(flavor: String = "vivoOrigin"): Result<SupabaseReleaseInfo?> =
        withContext(Dispatchers.IO) {
            val supa = fetchLatestAppRelease(flavor).getOrNull()
            val gh = fetchLatestFromGitHubReleases().getOrNull()
            val winner = when {
                supa != null && gh != null -> {
                    when {
                        gh.versionCode > supa.versionCode -> gh
                        gh.versionCode == supa.versionCode && gh.downloadUrl.contains("/releases/download/") ->
                            supa.copy(downloadUrl = gh.downloadUrl)
                        else -> supa
                    }
                }
                supa != null -> supa
                else -> gh
            }
            if (winner != null) Result.success(winner)
            else Result.failure(IllegalStateException("Unable to check for updates"))
        }

    private fun fetchLatestFromGitHubReleases(): Result<SupabaseReleaseInfo?> = runCatching {
        val req = Request.Builder()
            .url("https://api.github.com/repos/HariharasudhanRamesh/SkyWave/releases/latest?_t=${System.currentTimeMillis()}")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "SkyWave-Android/${BuildConfig.VERSION_NAME}")
            .header("Cache-Control", "no-cache")
            .get()
            .build()
        okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("GitHub HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string().orEmpty())
            val tag = json.optString("tag_name").trimStart('v', 'V')
            if (tag.isBlank()) return@use null
            val assets = json.optJSONArray("assets")
            val apkUrl = if (assets != null && assets.length() > 0) {
                assets.optJSONObject(0)?.optString("browser_download_url").orEmpty()
            } else BuildConfig.GITHUB_DOWNLOAD_URL
            val semCode = parseVersionToCode(tag)
            SupabaseReleaseInfo(
                versionName = "SkyWave-$tag",
                versionCode = semCode,
                downloadUrl = apkUrl.ifBlank { BuildConfig.GITHUB_DOWNLOAD_URL },
                releaseNotes = json.optString("body").ifBlank { "A new version of SkyWave is available." },
                publishedAt = json.optString("published_at")
            )
        }
    }

    private fun parseVersionToCode(version: String): Int {
        val parts = version.replace(Regex("[^0-9.]"), "").split(".").mapNotNull { it.toIntOrNull() }
        val major = parts.getOrElse(0) { 0 }
        val minor = parts.getOrElse(1) { 0 }
        val patch = parts.getOrElse(2) { 0 }
        return major * 100 + minor * 10 + patch
    }

    /**
     * Fetches curated music genres from public.genres.
     */
    suspend fun fetchGenres(): Result<List<SupabaseGenre>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        runCatching {
            val url = "$baseUrl/rest/v1/genres?select=name,slug,accent_color&order=sort_order.asc"
            val req = baseRequest(url).get().build()
            executeWithRetry(req).use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                val arr = JSONArray(body)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val name = obj.optString("name").ifBlank { continue }
                        add(
                            SupabaseGenre(
                                name = name,
                                slug = obj.optString("slug"),
                                accentColor = obj.optString("accent_color", "#38BDF8")
                            )
                        )
                    }
                }
            }
        }
    }

    /**
     * Signs up a new user using Supabase Auth email/password flow.
     * Passes explicit redirect_to so confirmation emails NEVER fall back to localhost:3000.
     * Returns null session if email confirmation is required by project settings.
     */
    suspend fun signUpWithPassword(
        email: String,
        password: String,
        redirectTo: String = DEFAULT_AUTH_REDIRECT_URL
    ): Result<SupabaseAuthSession?> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
            runCatching {
                val payload = JSONObject().apply {
                    put("email", email.trim())
                    put("password", password)
                }
                val encodedRedirect = java.net.URLEncoder.encode(redirectTo, "UTF-8")
                val req = baseRequest("$baseUrl/auth/v1/signup?redirect_to=$encodedRedirect")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                executeWithRetry(req, maxAttempts = 2).use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        error(formatAuthErrorMessage(resp.code, body, "Sign-up failed"))
                    }
                    val obj = JSONObject(body)
                    if (obj.optString("access_token").isBlank()) null else parseAuthSession(body)
                }
            }
        }

    /**
     * Fetches the authenticated user's profile info (id, email) from an access token
     * obtained via deep-link email confirmation callback.
     */
    suspend fun fetchUserFromToken(accessToken: String): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
            runCatching {
                val req = baseRequest("$baseUrl/auth/v1/user", bearerToken = accessToken).get().build()
                okHttpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val obj = JSONObject(body)
                    val id = obj.optString("id").ifBlank { error("Missing user ID") }
                    val email = obj.optString("email")
                    id to email
                }
            }
        }

    companion object {
        const val DEFAULT_AUTH_REDIRECT_URL = "https://hariharasudhanramesh.github.io/SkyWave/auth-callback.html"
        const val APP_DEEP_LINK_REDIRECT = "skywave://auth-callback"

        fun isValidEmail(email: String): Boolean {
            val clean = email.trim()
            if (clean.length < 5 || clean.length > 254 || !clean.contains("@")) return false
            val parts = clean.split("@")
            return parts.size == 2 && parts[0].isNotBlank() && parts[1].contains(".") && !parts[1].startsWith(".") && !parts[1].endsWith(".")
        }

        /**
         * Parses encoded query/fragment key=value parameters from `skywave://auth-callback` safely
         * without breaking `+`, `=`, or `&` inside tokens or error descriptions.
         */
        fun parseDeepLinkAuthParams(encodedFragment: String?, encodedQuery: String?): Map<String, String> {
            val raw = encodedFragment?.takeIf { it.isNotBlank() } ?: encodedQuery.orEmpty()
            if (raw.isBlank()) return emptyMap()
            return raw.split("&").mapNotNull { part ->
                val idx = part.indexOf("=")
                if (idx <= 0) return@mapNotNull null
                val k = runCatching { java.net.URLDecoder.decode(part.substring(0, idx), "UTF-8") }.getOrDefault(part.substring(0, idx))
                val v = runCatching { java.net.URLDecoder.decode(part.substring(idx + 1), "UTF-8") }.getOrDefault(part.substring(idx + 1))
                k to v
            }.toMap()
        }

        /**
         * Maps raw Supabase GoTrue HTTP error payloads into crisp, user-friendly login messages.
         */
        fun formatAuthErrorMessage(httpCode: Int, rawBody: String, fallback: String): String {
            val lower = rawBody.lowercase()
            return when {
                lower.contains("invalid login credentials") || lower.contains("invalid_credentials") ->
                    "Wrong email or password. Please check and try again."
                lower.contains("email not confirmed") || lower.contains("email_not_confirmed") ->
                    "Please verify your email first. Check your inbox or tap Resend Email."
                lower.contains("already registered") || lower.contains("user_already_exists") ->
                    "An account with this email already exists. Try signing in instead."
                lower.contains("password") && (lower.contains("weak") || lower.contains("short") || lower.contains("at least")) ->
                    "Please choose a stronger password (at least 6 characters)."
                httpCode == 429 || lower.contains("rate_limit") || lower.contains("too many") ->
                    "Too many attempts right now. Please wait a minute and try again."
                httpCode in 500..599 ->
                    "Auth server is temporarily busy (HTTP $httpCode). Please try again."
                else -> {
                    val extracted = Regex("\"(?:msg|error_description|message)\"\\s*:\\s*\"([^\"]+)\"")
                        .find(rawBody)?.groupValues?.getOrNull(1).orEmpty()
                    extracted.ifBlank { "$fallback (HTTP $httpCode)" }
                }
            }
        }
    }

    /**
     * Signs in an existing user using Supabase Auth email/password flow with transient retry.
     */
    suspend fun signInWithPassword(email: String, password: String): Result<SupabaseAuthSession> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
            runCatching {
                val payload = JSONObject().apply {
                    put("email", email.trim())
                    put("password", password)
                }
                val req = baseRequest("$baseUrl/auth/v1/token?grant_type=password")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                executeWithRetry(req, maxAttempts = 2).use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        error(formatAuthErrorMessage(resp.code, body, "Sign-in failed"))
                    }
                    parseAuthSession(body)
                }
            }
        }

    /**
     * Sends a password recovery email via Supabase Auth with explicit redirect URL.
     */
    suspend fun resetPasswordForEmail(
        email: String,
        redirectTo: String = DEFAULT_AUTH_REDIRECT_URL
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        runCatching {
            val payload = JSONObject().apply { put("email", email.trim()) }
            val encodedRedirect = java.net.URLEncoder.encode(redirectTo, "UTF-8")
            val req = baseRequest("$baseUrl/auth/v1/recover?redirect_to=$encodedRedirect")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            executeWithRetry(req, maxAttempts = 2).use { resp ->
                if (!resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    error(formatAuthErrorMessage(resp.code, body, "Password reset failed"))
                }
                Unit
            }
        }
    }

    /**
     * Resends the Supabase sign-up verification email if the user hasn't confirmed yet.
     */
    suspend fun resendConfirmationEmail(
        email: String,
        redirectTo: String = DEFAULT_AUTH_REDIRECT_URL
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        runCatching {
            val payload = JSONObject().apply {
                put("type", "signup")
                put("email", email.trim())
            }
            val encodedRedirect = java.net.URLEncoder.encode(redirectTo, "UTF-8")
            val req = baseRequest("$baseUrl/auth/v1/resend?redirect_to=$encodedRedirect")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            executeWithRetry(req, maxAttempts = 2).use { resp ->
                if (!resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    error(formatAuthErrorMessage(resp.code, body, "Could not resend confirmation email"))
                }
                Unit
            }
        }
    }

    /**
     * Refreshes an expired Supabase Auth JWT using the stored refresh token.
     */
    suspend fun refreshAuthSession(refreshToken: String): Result<SupabaseAuthSession> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
            if (refreshToken.isBlank()) return@withContext Result.failure(IllegalStateException("Missing refresh token"))
            runCatching {
                val payload = JSONObject().apply {
                    put("refresh_token", refreshToken.trim())
                }
                val req = baseRequest("$baseUrl/auth/v1/token?grant_type=refresh_token")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                okHttpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("Refresh failed (HTTP ${resp.code})")
                    parseAuthSession(body)
                }
            }
        }

    /**
     * Upserts the signed-in user's full SkyWave cloud backup snapshot into
     * RLS-protected `public.skywave_cloud_backups`.
     */
    suspend fun upsertCloudBackup(
        accessToken: String,
        userId: String,
        email: String,
        payloadJson: String,
        avatarDataUrl: String?,
        likedCount: Int,
        playlistsCount: Int,
        historyCount: Int,
        recentSearchesCount: Int,
        appVersion: String = BuildConfig.VERSION_NAME
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        runCatching {
            val payloadObj = JSONObject(payloadJson)
            val body = JSONObject().apply {
                put("user_id", userId)
                put("email", email)
                put("payload", payloadObj)
                if (!avatarDataUrl.isNullOrBlank()) put("avatar_data_url", avatarDataUrl) else put("avatar_data_url", JSONObject.NULL)
                put("liked_count", likedCount)
                put("playlists_count", playlistsCount)
                put("history_count", historyCount)
                put("recent_searches_count", recentSearchesCount)
                put("app_version", appVersion)
                put("updated_at", java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }.format(java.util.Date()))
            }
            val req = baseRequest("$baseUrl/rest/v1/skywave_cloud_backups", bearerToken = accessToken)
                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
            executeWithRetry(req, maxAttempts = 2).use { resp ->
                if (!resp.isSuccessful) error("Cloud backup failed (HTTP ${resp.code})")
                Unit
            }
        }
    }

    /**
     * Fetches the signed-in user's latest SkyWave cloud backup snapshot from Supabase.
     * Returns null if no backup exists yet for this account.
     */
    suspend fun fetchCloudBackup(
        accessToken: String,
        userId: String
    ): Result<SupabaseCloudBackup?> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        runCatching {
            val bust = System.currentTimeMillis()
            val encodedUid = java.net.URLEncoder.encode(userId, "UTF-8")
            val url = "$baseUrl/rest/v1/skywave_cloud_backups?select=user_id,email,payload,avatar_data_url,liked_count,playlists_count,history_count,recent_searches_count,app_version,updated_at&user_id=eq.$encodedUid&limit=1&_t=$bust"
            val req = baseRequest(url, bearerToken = accessToken)
                .header("Cache-Control", "no-cache, no-store")
                .header("Pragma", "no-cache")
                .get()
                .build()
            executeWithRetry(req, maxAttempts = 2).use { resp ->
                if (!resp.isSuccessful) error("Cloud restore failed (HTTP ${resp.code})")
                val arr = JSONArray(resp.body?.string().orEmpty())
                val obj = arr.optJSONObject(0) ?: return@use null
                val payloadVal = obj.optJSONObject("payload")?.toString() ?: "{}"
                val rawAvatar = if (obj.isNull("avatar_data_url")) null else obj.optString("avatar_data_url").takeIf { it.isNotBlank() }
                SupabaseCloudBackup(
                    userId = obj.optString("user_id", userId),
                    email = obj.optString("email"),
                    payloadJson = payloadVal,
                    avatarDataUrl = rawAvatar,
                    likedCount = obj.optInt("liked_count", 0),
                    playlistsCount = obj.optInt("playlists_count", 0),
                    historyCount = obj.optInt("history_count", 0),
                    recentSearchesCount = obj.optInt("recent_searches_count", 0),
                    appVersion = obj.optString("app_version"),
                    updatedAt = obj.optString("updated_at")
                )
            }
        }
    }

    /**
     * Syncs a liked track into public.favorites for an authenticated user (RLS enforced).
     */
    suspend fun syncFavoriteTrack(
        accessToken: String,
        userId: String,
        externalTrackId: String,
        title: String,
        artistName: String,
        artworkUrl: String,
        durationMs: Long
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        runCatching {
            val payload = JSONObject().apply {
                put("user_id", userId)
                put("external_track_id", externalTrackId)
                put("title", title)
                put("artist_name", artistName)
                put("artwork_url", artworkUrl)
                put("duration_ms", durationMs)
            }
            val req = baseRequest("$baseUrl/rest/v1/favorites", bearerToken = accessToken)
                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Sync failed (HTTP ${resp.code})")
                Unit
            }
        }
    }

    private fun executeWithRetry(req: Request, maxAttempts: Int = 3): okhttp3.Response {
        var attempt = 0
        var lastError: Throwable? = null
        while (attempt < maxAttempts) {
            attempt++
            try {
                val resp = okHttpClient.newCall(req).execute()
                if (resp.code == 429 || resp.code in 500..599) {
                    if (attempt < maxAttempts) {
                        resp.close()
                        Thread.sleep(250L * attempt)
                        continue
                    }
                }
                return resp
            } catch (e: java.io.IOException) {
                lastError = e
                if (attempt >= maxAttempts) throw e
                Thread.sleep(250L * attempt)
            }
        }
        throw lastError ?: IllegalStateException("Supabase request failed")
    }

    private fun baseRequest(url: String, bearerToken: String? = null): Request.Builder {
        require(url.startsWith("https://")) { "Only HTTPS endpoints are permitted" }
        return Request.Builder()
            .url(url)
            .header("apikey", publishableKey)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .apply {
                if (!bearerToken.isNullOrBlank()) {
                    header("Authorization", "Bearer $bearerToken")
                }
            }
    }

    private fun parseAuthSession(body: String): SupabaseAuthSession {
        val obj = JSONObject(body)
        val user = obj.optJSONObject("user") ?: error("Missing user in auth response")
        return SupabaseAuthSession(
            accessToken = obj.optString("access_token").ifBlank { error("Missing access token") },
            refreshToken = obj.optString("refresh_token"),
            userId = user.optString("id").ifBlank { error("Missing user ID") },
            email = user.optString("email")
        )
    }
}
