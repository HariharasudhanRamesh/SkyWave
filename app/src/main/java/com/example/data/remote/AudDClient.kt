package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class AudDMatchResult(
    val title: String,
    val artist: String,
    val album: String = "",
    val releaseDate: String = "",
    val spotifyUrl: String = "",
    val artworkUrl: String = ""
) {
    val searchQuery: String get() = "$title $artist".trim()
}

/**
 * Real AudD Music Recognition API client (`https://api.audd.io/`).
 * Reads `AUDD_API_TOKEN` safely from BuildConfig (populated from gitignored `.env`
 * or CI secrets — never hardcoded in source control).
 */
class AudDClient(
    private val apiToken: String = BuildConfig.AUDD_API_TOKEN,
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    val isConfigured: Boolean
        get() = apiToken.isNotBlank() && !apiToken.startsWith("YOUR_")

    suspend fun identifyAudioFile(audioFile: File): Result<AudDMatchResult?> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException("AudD token not configured in this build"))
        }
        if (!audioFile.exists() || audioFile.length() < 2048L) {
            return@withContext Result.failure(IllegalArgumentException("Recorded audio sample is too short"))
        }
        runCatching {
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("api_token", apiToken)
                .addFormDataPart("return", "apple_music,spotify")
                .addFormDataPart(
                    "file",
                    audioFile.name,
                    audioFile.asRequestBody("audio/mp4".toMediaType())
                )
                .build()
            val req = Request.Builder()
                .url("https://api.audd.io/")
                .post(multipart)
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("AudD HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                parseAudDResponse(body)
            }
        }
    }

    companion object {
        fun parseAudDResponse(jsonBody: String): AudDMatchResult? {
            val trimmed = jsonBody.trim()
            if (trimmed.isEmpty() || !trimmed.startsWith("{")) return null
            val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return null
            if (root.optString("status") != "success") return null
            val result = root.optJSONObject("result") ?: return null
            val title = result.optString("title").trim()
            if (title.isEmpty()) return null
            val artist = result.optString("artist").trim()
            val album = result.optString("album").trim()
            val releaseDate = result.optString("release_date").trim()
            val spotifyObj = result.optJSONObject("spotify")
            val spotifyUrl = spotifyObj?.optJSONObject("external_urls")?.optString("spotify").orEmpty()
            val artworkUrl = spotifyObj?.optJSONObject("album")?.optJSONArray("images")
                ?.optJSONObject(0)?.optString("url").orEmpty()
                .ifBlank {
                    result.optJSONObject("apple_music")?.optJSONObject("artwork")
                        ?.optString("url").orEmpty()
                        .replace("{w}", "500").replace("{h}", "500")
                }
            return AudDMatchResult(
                title = title,
                artist = artist,
                album = album,
                releaseDate = releaseDate,
                spotifyUrl = spotifyUrl,
                artworkUrl = artworkUrl
            )
        }
    }
}
