package com.example.data.remote

import org.json.JSONObject
import java.util.Locale

/**
 * Centralized, remotely-overridable InnerTube configuration.
 * Loaded with safe built-in defaults and updated asynchronously from Supabase `public.app_config`
 * so client versions, User-Agents, and fallback order can evolve without requiring an APK reinstall.
 */
object InnerTubeConfig {
    data class ClientOverride(
        val clientVersion: String,
        val userAgent: String
    )

    @Volatile
    var webRemixVersion: String = "1.20250115.01.00"
        private set

    @Volatile
    var regionCode: String = runCatching {
        Locale.getDefault().country.uppercase(Locale.US).ifBlank { "IN" }
    }.getOrDefault("IN")
        private set

    @Volatile
    var languageCode: String = runCatching {
        Locale.getDefault().language.lowercase(Locale.US).ifBlank { "en" }
    }.getOrDefault("en")
        private set

    @Volatile
    var clientOrder: List<String> = listOf(
        "ANDROID",
        "IOS",
        "ANDROID_VR",
        "IOS_20.51",
        "ANDROID_VR_1.60",
        "ANDROID_MUSIC",
        "TV_EMBED",
        "MWEB"
    )
        private set

    @Volatile
    private var overrides: Map<String, ClientOverride> = emptyMap()

    fun getOverride(clientKey: String): ClientOverride? = overrides[clientKey]

    /**
     * Safely applies JSON received from Supabase `public.app_config` (`key = 'innertube_config'`).
     * Malformed or empty fields keep the built-in verified defaults.
     */
    fun applyRemoteJson(json: JSONObject) {
        runCatching {
            json.optString("web_remix_version").trim().takeIf { it.isNotBlank() }?.let {
                webRemixVersion = it
            }
            json.optString("region").trim().uppercase(Locale.US).takeIf { it.length == 2 }?.let {
                // Keep explicit device region unless remote specifies a valid override
                if (regionCode.isBlank()) regionCode = it
            }
            json.optJSONArray("client_order")?.let { arr ->
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        arr.optString(i).trim().takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
                if (list.isNotEmpty()) clientOrder = list
            }
            json.optJSONObject("clients")?.let { clientsObj ->
                val next = overrides.toMutableMap()
                val keys = clientsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = clientsObj.optJSONObject(key) ?: continue
                    val ver = obj.optString("clientVersion").trim()
                    val ua = obj.optString("userAgent").trim()
                    if (ver.isNotBlank() && ua.isNotBlank()) {
                        next[key] = ClientOverride(clientVersion = ver, userAgent = ua)
                    }
                }
                overrides = next
            }
        }
    }
}
