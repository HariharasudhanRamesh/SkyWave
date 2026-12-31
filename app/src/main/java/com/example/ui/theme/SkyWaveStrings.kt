package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.AppLanguage

data class SkyWaveUiStrings(
    val feed: String,
    val stats: String,
    val search: String,
    val library: String,
    val settings: String,
    val quickPicks: String,
    val startMix: String,
    val playNext: String,
    val addToQueue: String,
    val download: String,
    val searchPlaceholder: String,
    val searchSettings: String,
    val wrappedTitle: String,
    val likedSongs: String,
    val downloads: String,
    val playlists: String,
    val localSongs: String
)

private val EnglishStrings = SkyWaveUiStrings(
    feed = "Feed",
    stats = "Stats",
    search = "Search",
    library = "Library",
    settings = "Settings",
    quickPicks = "Quick Picks",
    startMix = "Start Mix",
    playNext = "Play Next",
    addToQueue = "Add to Queue",
    download = "Download",
    searchPlaceholder = "Songs, videos, albums, artists…",
    searchSettings = "Search settings…",
    wrappedTitle = "SkyWave Wrapped",
    likedSongs = "Liked",
    downloads = "Downloads",
    playlists = "Playlists",
    localSongs = "Local"
)

private val TamilStrings = SkyWaveUiStrings(
    feed = "முகப்பு",
    stats = "புள்ளிவிவரம்",
    search = "தேடல்",
    library = "நூலகம்",
    settings = "அமைப்புகள்",
    quickPicks = "விரைவு தேர்வுகள்",
    startMix = "மிக்ஸ் தொடங்கு",
    playNext = "அடுத்து இயக்கு",
    addToQueue = "வரிசையில் சேர்",
    download = "பதிவிறக்கம்",
    searchPlaceholder = "பாடல், வீடியோ, கலைஞர் தேடு…",
    searchSettings = "அமைப்புகளில் தேடு…",
    wrappedTitle = "SkyWave சுருக்கம்",
    likedSongs = "பிடித்தவை",
    downloads = "பதிவிறக்கங்கள்",
    playlists = "பிளேலிஸ்ட்கள்",
    localSongs = "லோக்கல்"
)

fun stringsFor(language: AppLanguage): SkyWaveUiStrings = when (language) {
    AppLanguage.EN -> EnglishStrings
    AppLanguage.TA -> TamilStrings
}

val LocalSkyWaveStrings = staticCompositionLocalOf { EnglishStrings }
