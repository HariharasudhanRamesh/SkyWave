package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.DEFAULT_MOOD_CATEGORIES
import com.example.model.ExploreGenreChip
import com.example.model.MediaItemType
import com.example.model.SearchFilter
import com.example.model.TrackItem
import com.example.model.formatDuration
import com.example.ui.components.ArtworkImage
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassDialog
import com.example.ui.components.ShareCardGenerator
import com.example.ui.components.TrackRowItem
import com.example.ui.components.springClickable
import com.example.ui.theme.LocalSkyWaveGlass
import com.example.ui.theme.LocalSkyWaveStrings

private data class VoiceLangOption(val label: String, val tag: String?)

private val VOICE_LANGUAGES = listOf(
    VoiceLangOption("Auto", null),
    VoiceLangOption("Tamil", "ta-IN"),
    VoiceLangOption("Hindi", "hi-IN"),
    VoiceLangOption("Telugu", "te-IN"),
    VoiceLangOption("Malayalam", "ml-IN"),
    VoiceLangOption("Kannada", "kn-IN"),
    VoiceLangOption("Bengali", "bn-IN"),
    VoiceLangOption("Marathi", "mr-IN"),
    VoiceLangOption("Gujarati", "gu-IN"),
    VoiceLangOption("Punjabi", "pa-IN"),
    VoiceLangOption("English", "en-IN"),
    VoiceLangOption("English US", "en-US")
)

@Composable
fun SearchScreen(
    query: String,
    activeFilter: SearchFilter,
    suggestions: List<String>,
    recentSearches: List<String> = emptyList(),
    exploreChips: List<ExploreGenreChip> = emptyList(),
    results: List<TrackItem>,
    isSearching: Boolean,
    isLoadingMore: Boolean = false,
    canLoadMore: Boolean = false,
    errorMessage: String?,
    currentTrackId: String?,
    isPlaying: Boolean,
    bottomPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onRemoveRecentSearch: (String) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    onFilterChange: (SearchFilter) -> Unit,
    onLoadMore: () -> Unit = {},
    onExploreChipClick: (ExploreGenreChip) -> Unit = { onSearchSubmit(it.query) },
    onItemClick: (TrackItem, List<TrackItem>) -> Unit,
    onItemMoreClick: (TrackItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val strings = LocalSkyWaveStrings.current
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()

    var selectedVoiceLang by remember { mutableStateOf(VOICE_LANGUAGES.first()) }
    var showVoiceDialog by remember { mutableStateOf(false) }
    var showIdentifyDialog by remember { mutableStateOf(false) }
    var voiceTranscript by remember { mutableStateOf("") }
    var voiceStatus by remember { mutableStateOf("Listening… speak any song, artist or lyric") }
    var isListeningVoice by remember { mutableStateOf(false) }
    var identifyTranscript by remember { mutableStateOf("") }
    var identifyStatus by remember { mutableStateOf("Tap Start to listen to a playing song or sing lyrics") }
    var isListeningIdentify by remember { mutableStateOf(false) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    // Infinite scroll trigger when user scrolls within 3 items of the end
    val shouldLoadMore by remember(canLoadMore, isLoadingMore, isSearching, results.size) {
        derivedStateOf {
            if (!canLoadMore || isLoadingMore || isSearching || results.isEmpty()) return@derivedStateOf false
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val totalItems = listState.layoutInfo.totalItemsCount
            totalItems > 0 && lastVisible >= totalItems - 3
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore()
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                onQueryChange(spoken)
                onSearchSubmit(spoken)
            }
        }
    }

    // Pure in-app Liquid Glass Voice Search (NO dark Google dialog popup!)
    val startInAppVoiceSearch: (VoiceLangOption) -> Unit = { langOpt ->
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            voiceStatus = "Built-in speech recognizer unavailable. Try Google Voice fallback below."
            isListeningVoice = false
        } else {
            runCatching { speechRecognizer?.destroy() }
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = sr
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListeningVoice = true
                    voiceStatus = "Listening (${langOpt.label})… speak a song, artist or lyric"
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListeningVoice = false
                    voiceStatus = "Searching YouTube Music…"
                }
                override fun onError(error: Int) {
                    isListeningVoice = false
                    voiceStatus = "Didn't catch that. Tap the mic to try again."
                }
                override fun onResults(results: Bundle?) {
                    isListeningVoice = false
                    val hit = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                    if (hit.isNotEmpty()) {
                        voiceTranscript = hit
                        showVoiceDialog = false
                        onQueryChange(hit)
                        onSearchSubmit(hit)
                    } else {
                        voiceStatus = "No speech detected. Tap the mic to speak again."
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val part = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                    if (part.isNotEmpty()) voiceTranscript = part
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val recIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                langOpt.tag?.let { tag ->
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, tag)
                }
            }
            voiceTranscript = ""
            sr.startListening(recIntent)
        }
    }

    val voicePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startInAppVoiceSearch(selectedVoiceLang)
        else voiceStatus = "Microphone permission is required for voice search."
    }

    val launchVoiceFallback: (VoiceLangOption) -> Unit = { langOpt ->
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a song, artist or lyric (${langOpt.label})…")
            if (langOpt.tag != null) {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langOpt.tag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langOpt.tag)
                putExtra("android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES", arrayOf(langOpt.tag, "en-IN"))
            }
        }
        runCatching {
            voiceSearchLauncher.launch(intent)
        }.onFailure {
            Toast.makeText(context, "Voice search unavailable on this device", Toast.LENGTH_SHORT).show()
        }
    }

    val startIdentifyListening: () -> Unit = {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            identifyStatus = "Built-in speech/audio recognizer unavailable. Try Google Sound Search below."
            isListeningIdentify = false
        } else {
            runCatching { speechRecognizer?.destroy() }
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = sr
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListeningIdentify = true
                    identifyStatus = "Listening… sing, hum or play song lyrics (${selectedVoiceLang.label})"
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListeningIdentify = false
                    identifyStatus = "Matching detected lyrics on YouTube Music…"
                }
                override fun onError(error: Int) {
                    isListeningIdentify = false
                    identifyStatus = "No clear lyrics detected. Move closer to the music or use Google Sound Search."
                }
                override fun onResults(results: Bundle?) {
                    isListeningIdentify = false
                    val hit = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                    if (hit.isNotEmpty()) {
                        identifyTranscript = hit
                        showIdentifyDialog = false
                        onQueryChange(hit)
                        onSearchSubmit(hit)
                        Toast.makeText(context, "Searching match for \"$hit\"", Toast.LENGTH_SHORT).show()
                    } else {
                        identifyStatus = "Could not catch the lyrics. Try again or pick another language."
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val part = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                    if (part.isNotEmpty()) identifyTranscript = part
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val recIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                selectedVoiceLang.tag?.let { tag ->
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, tag)
                }
            }
            identifyTranscript = ""
            sr.startListening(recIntent)
        }
    }

    val recordAudioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startIdentifyListening()
        else identifyStatus = "Microphone permission is required to listen and identify songs."
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { speechRecognizer?.destroy() } }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Compact Search Header + Sleek Pill Search Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = strings.search,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search songs, moods or lyrics…", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                textStyle = MaterialTheme.typography.bodyMedium,
                leadingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            keyboard?.hide()
                            onQueryChange("")
                        }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = glass.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = glass.accent, modifier = Modifier.size(18.dp))
                    }
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.size(32.dp).testTag("clear_search_button")
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                showVoiceDialog = true
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) startInAppVoiceSearch(selectedVoiceLang)
                                else voicePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier.size(32.dp).testTag("voice_search_button")
                        ) {
                            Icon(
                                Icons.Filled.Mic,
                                contentDescription = "Voice search (all languages)",
                                tint = glass.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                showIdentifyDialog = true
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) startIdentifyListening()
                                else recordAudioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier.size(32.dp).testTag("identify_song_button")
                        ) {
                            Icon(
                                Icons.Filled.GraphicEq,
                                contentDescription = "Identify playing song",
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    keyboard?.hide()
                    onSearchSubmit(query)
                }),
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = glass.glassSurfaceStrong,
                    unfocusedContainerColor = glass.glassSurface,
                    focusedBorderColor = glass.accent,
                    unfocusedBorderColor = glass.glassBorder,
                    cursorColor = glass.accent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("search_input")
            )
            // Compact AI Smart Search interpretation pill (mood / vibe / lyric expansion)
            val aiHint = remember(query) {
                if (query.trim().length >= 3) com.example.data.SkyWaveAiEngine.interpretSmartSearch(query) else null
            }
            if (aiHint != null && aiHint.badgeText.isNotBlank()) {
                Surface(
                    onClick = {
                        keyboard?.hide()
                        onSearchSubmit(aiHint.optimizedQuery)
                    },
                    color = Color(0xFF10B981).copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(0.65.dp, Color(0xFF34D399).copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "${aiHint.badgeText} → Tap to smart search \"${aiHint.optimizedQuery.take(28)}\"",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF6EE7B7),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Compact Horizontal Filter Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            items(SearchFilter.entries, key = { it.name }) { filter ->
                GlassFilterChip(
                    label = filter.label,
                    selected = filter == activeFilter,
                    onClick = { onFilterChange(filter) },
                    modifier = Modifier.testTag("search_filter_${filter.name.lowercase()}")
                )
            }
        }

        val mergedChips = remember(exploreChips) {
            buildList {
                DEFAULT_MOOD_CATEGORIES.forEach { cat ->
                    add(ExploreGenreChip(cat.title, cat.query, null, null, cat.accentHex))
                }
                exploreChips.forEach { remote ->
                    if (none { it.title.equals(remote.title, ignoreCase = true) }) {
                        add(remote)
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 10.dp,
                end = 10.dp,
                top = 2.dp,
                bottom = bottomPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Autocomplete live suggestions while typing
            if (suggestions.isNotEmpty() && results.isEmpty() && !isSearching) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            suggestions.forEachIndexed { idx, s ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable {
                                            keyboard?.hide()
                                            onSearchSubmit(s)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Search, contentDescription = null, tint = glass.accent, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = s,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(Icons.Filled.NorthWest, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                }
                                if (idx < suggestions.lastIndex) {
                                    HorizontalDivider(
                                        color = glass.glassBorder.copy(alpha = 0.25f),
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Loading state: Liquid Glass Shimmer Skeleton placeholders
            if (isSearching) {
                item {
                    SearchShimmerSkeleton()
                }
            }

            // Empty / Error state
            if (!isSearching && results.isEmpty() && errorMessage != null && query.isNotBlank()) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = glass.accentBright, modifier = Modifier.size(32.dp))
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (activeFilter == SearchFilter.LOCAL) {
                                    "Try checking your linked local folder or offline downloads."
                                } else {
                                    "Try another tab or keyword."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Pre-Search State: Keyed compact Recent Searches + Explore Genres & Moods chip grid
            if (query.isBlank() && results.isEmpty() && !isSearching) {
                if (recentSearches.isNotEmpty()) {
                    item(key = "recent_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent searches",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            TextButton(
                                onClick = onClearRecentSearches,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Clear all", style = MaterialTheme.typography.labelMedium, color = glass.accentBright, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    items(recentSearches.take(10), key = { "rec_$it" }, contentType = { "recent_row" }) { q ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(glass.glassSurface.copy(alpha = 0.56f))
                                .border(0.55.dp, glass.accentBright.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                                .clickable {
                                    keyboard?.hide()
                                    onSearchSubmit(q)
                                }
                                .padding(start = 10.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(glass.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.History, contentDescription = null, tint = glass.accentBright, modifier = Modifier.size(13.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = q,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(onClick = { onRemoveRecentSearch(q) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }

                item(key = "explore_header") {
                    Text(
                        text = "Explore genres & moods",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                items(mergedChips.chunked(2), key = { row -> "exp_${row.first().title}" }, contentType = { "explore_row" }) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { chip ->
                            val tileColor = Color(chip.accentHex)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                tileColor.copy(alpha = 0.85f),
                                                tileColor.copy(alpha = 0.36f)
                                            )
                                        )
                                    )
                                    .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        keyboard?.hide()
                                        onExploreChipClick(chip)
                                    }
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = chip.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.align(Alignment.TopStart)
                                )
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.38f),
                                    modifier = Modifier.size(20.dp).align(Alignment.BottomEnd)
                                )
                            }
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Active Results: Highlighted "TOP ..." Hero Card + Remaining List
            if (results.isNotEmpty() && !isSearching) {
                val topResult = results.first()
                val restResults = results.drop(1)

                if (activeFilter != SearchFilter.LOCAL) {
                    item(key = "top_hero_${activeFilter.name}_${topResult.id}") {
                        TopResultHeroCard(
                            item = topResult,
                            badge = activeFilter.heroBadge,
                            isCurrent = topResult.id == currentTrackId,
                            isPlaying = isPlaying,
                            onClick = { onItemClick(topResult, results) },
                            onMoreClick = { onItemMoreClick(topResult) }
                        )
                    }
                }

                val listToShow = if (activeFilter == SearchFilter.LOCAL) results else restResults
                if (listToShow.isNotEmpty()) {
                    if (activeFilter == SearchFilter.VIDEOS || activeFilter == SearchFilter.LIVE) {
                        items(listToShow, key = { "vid_${it.id}" }) { vid ->
                            VideoSearchRowCard(
                                video = vid,
                                isCurrent = vid.id == currentTrackId,
                                onClick = { onItemClick(vid, results) },
                                onMoreClick = { onItemMoreClick(vid) }
                            )
                        }
                    } else {
                        items(listToShow, key = { "res_${it.id}" }, contentType = { "track_row" }) { item ->
                            TrackRowItem(
                                track = item,
                                isCurrent = item.id == currentTrackId,
                                isPlaying = isPlaying,
                                compact = true,
                                onClick = { onItemClick(item, results) },
                                onMoreClick = { onItemMoreClick(item) },
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                        }
                    }
                }

                if (isLoadingMore) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = glass.accentBright,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showVoiceDialog) {
        val voicePulse = rememberInfiniteTransition(label = "voice_glass_pulse")
        val ringScale by voicePulse.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.24f,
            animationSpec = infiniteRepeatable(tween(980, easing = LinearEasing), RepeatMode.Reverse),
            label = "voice_ring_scale"
        )
        LiquidGlassDialog(
            onDismiss = {
                runCatching { speechRecognizer?.stopListening(); speechRecognizer?.cancel() }
                isListeningVoice = false
                showVoiceDialog = false
            }
        ) {
            Text(
                "Voice Search",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(98.dp)
                            .scale(if (isListeningVoice) ringScale else 1f)
                            .clip(CircleShape)
                            .background(glass.accentBright.copy(alpha = if (isListeningVoice) 0.28f else 0.12f))
                            .border(1.5.dp, glass.accentBright.copy(alpha = 0.55f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFFBAE6FD), glass.accentBright, glass.accent)))
                            .border(1.5.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                            .springClickable(pressedScale = 0.88f) {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) startInAppVoiceSearch(selectedVoiceLang)
                                else voicePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = "Speak", tint = Color(0xFF021626), modifier = Modifier.size(32.dp))
                    }
                }
            }
            Text(
                text = if (voiceTranscript.isNotBlank()) "\"$voiceTranscript\"" else voiceStatus,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (voiceTranscript.isNotBlank()) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (voiceTranscript.isNotBlank()) Color.White else Color(0xFFCFE8FF),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VOICE_LANGUAGES) { opt ->
                    GlassFilterChip(
                        label = opt.label,
                        selected = opt == selectedVoiceLang,
                        onClick = {
                            selectedVoiceLang = opt
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) startInAppVoiceSearch(opt)
                        }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    runCatching { speechRecognizer?.stopListening(); speechRecognizer?.cancel() }
                    isListeningVoice = false
                    showVoiceDialog = false
                }) {
                    Text("Close", color = Color(0xFFBAE6FD), fontWeight = FontWeight.Bold)
                }
                if (voiceTranscript.isNotBlank()) {
                    Button(
                        onClick = {
                            val q = voiceTranscript
                            runCatching { speechRecognizer?.stopListening() }
                            isListeningVoice = false
                            showVoiceDialog = false
                            onQueryChange(q)
                            onSearchSubmit(q)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = glass.accentBright),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Search", color = Color(0xFF021626), fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    TextButton(onClick = {
                        showVoiceDialog = false
                        launchVoiceFallback(selectedVoiceLang)
                    }) {
                        Text("System Mic", color = glass.accentBright, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showIdentifyDialog) {
        val idScope = rememberCoroutineScope()
        val audDClient = remember { com.example.data.remote.AudDClient() }
        var isAudDScanning by remember { mutableStateOf(false) }
        val pulseTransition = rememberInfiniteTransition(label = "sonar_pulse")
        val ringScale by pulseTransition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.25f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
            label = "sonar_scale"
        )
        LiquidGlassDialog(
            onDismiss = {
                runCatching { speechRecognizer?.stopListening(); speechRecognizer?.cancel() }
                isListeningIdentify = false
                showIdentifyDialog = false
            }
        ) {
            Text(
                "Identify Song",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .scale(if (isListeningIdentify) ringScale else 1f)
                            .clip(CircleShape)
                            .background(Color(0xFF34D399).copy(alpha = if (isListeningIdentify) 0.28f else 0.12f))
                            .border(1.5.dp, Color(0xFF34D399).copy(alpha = 0.55f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF34D399))))
                            .border(1.5.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                            .springClickable(pressedScale = 0.88f) {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) startIdentifyListening()
                                else recordAudioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = "Listen", tint = Color(0xFF021626), modifier = Modifier.size(32.dp))
                    }
                }
            }
            Text(
                text = if (identifyTranscript.isNotBlank()) "\"$identifyTranscript\"" else identifyStatus,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (identifyTranscript.isNotBlank()) FontWeight.Bold else FontWeight.Normal
                ),
                textAlign = TextAlign.Center,
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(VOICE_LANGUAGES.take(7)) { opt ->
                    GlassFilterChip(
                        label = opt.label,
                        selected = opt == selectedVoiceLang,
                        onClick = { selectedVoiceLang = opt }
                    )
                }
            }
            if (audDClient.isConfigured) {
                Button(
                    onClick = {
                        if (isAudDScanning) return@Button
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!hasPerm) {
                            recordAudioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            return@Button
                        }
                        runCatching { speechRecognizer?.stopListening(); speechRecognizer?.cancel() }
                        isListeningIdentify = false
                        isAudDScanning = true
                        identifyStatus = "Recording 5s audio sample for AudD AI…"
                        idScope.launch {
                            val sample = java.io.File(context.cacheDir, "audd_sample.m4a")
                            var recorder: android.media.MediaRecorder? = null
                            try {
                                withContext(Dispatchers.IO) {
                                    recorder = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                        android.media.MediaRecorder(context)
                                    } else {
                                        @Suppress("DEPRECATION")
                                        android.media.MediaRecorder()
                                    }.apply {
                                        setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
                                        setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
                                        setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
                                        setAudioSamplingRate(44100)
                                        setAudioEncodingBitRate(96000)
                                        setOutputFile(sample.absolutePath)
                                        prepare()
                                        start()
                                    }
                                }
                                delay(5000L)
                                withContext(Dispatchers.IO) {
                                    runCatching { recorder?.stop() }
                                    runCatching { recorder?.release() }
                                    recorder = null
                                }
                                identifyStatus = "Matching audio fingerprint via AudD…"
                                val res = audDClient.identifyAudioFile(sample)
                                res.onSuccess { match ->
                                    if (match != null) {
                                        identifyTranscript = "${match.title} — ${match.artist}"
                                        showIdentifyDialog = false
                                        onSearchSubmit(match.searchQuery)
                                    } else {
                                        identifyStatus = "No exact fingerprint match. Try closer to speaker or use lyrics mic."
                                    }
                                }.onFailure { err ->
                                    identifyStatus = "AudD lookup error: ${err.message?.take(48) ?: "try again"}"
                                }
                            } catch (e: Exception) {
                                identifyStatus = "Mic capture failed: ${e.message?.take(44) ?: "error"}"
                            } finally {
                                runCatching { recorder?.release() }
                                runCatching { sample.delete() }
                                isAudDScanning = false
                            }
                        }
                    },
                    enabled = !isAudDScanning,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF10B981),
                        contentColor = Color(0xFF021626)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (isAudDScanning) "Listening & Matching via AudD…" else "Identify via AudD Audio Fingerprint (5s)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    runCatching {
                        val fallback = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/search?q=what+song+is+this"))
                        fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(fallback)
                    }
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Instrumental? Open Google Sound Search", style = MaterialTheme.typography.labelSmall, color = glass.accentBright)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    runCatching { speechRecognizer?.stopListening(); speechRecognizer?.cancel() }
                    isListeningIdentify = false
                    showIdentifyDialog = false
                }) {
                    Text("Close", color = Color(0xFFBAE6FD), fontWeight = FontWeight.Bold)
                }
                if (identifyTranscript.isNotBlank()) {
                    Button(
                        onClick = {
                            val q = identifyTranscript
                            runCatching { speechRecognizer?.stopListening() }
                            isListeningIdentify = false
                            showIdentifyDialog = false
                            onQueryChange(q)
                            onSearchSubmit(q)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = glass.accentBright),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Find Song", color = Color(0xFF021626), fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    Button(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) startIdentifyListening()
                            else recordAudioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF34D399)),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(if (isListeningIdentify) "Listening…" else "Listen Again", color = Color(0xFF02200D), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopResultHeroCard(
    item: TrackItem,
    badge: String,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    val isArtist = item.type == MediaItemType.ARTIST
    val isVideo = item.type == MediaItemType.VIDEO || item.isVideo
    val isPlayable = item.type == MediaItemType.SONG || item.type == MediaItemType.VIDEO || item.type == MediaItemType.PODCAST

    LiquidGlassCard(
        strong = true,
        shape = RoundedCornerShape(26.dp),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .testTag("search_top_hero_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (item.isLive) Color(0xFFEF4444).copy(alpha = 0.90f) else glass.accent.copy(alpha = 0.24f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (item.isLive) "● LIVE NOW" else badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (item.isLive) Color.White else glass.accentBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    val ctx = LocalContext.current
                    IconButton(
                        onClick = {
                            if (isPlayable) ShareCardGenerator.launchShareTrackCard(ctx, item, preferWhatsApp = true)
                            else ShareCardGenerator.launchShareText(
                                ctx,
                                "Share ${item.title}",
                                "Check out ${item.title} (${item.subtitle}) on SkyWave!\nhttps://skywave-app.vercel.app"
                            )
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share", tint = Color(0xFF34D399), modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onMoreClick, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (isVideo) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    ArtworkImage(
                        url = item.highResThumbnail,
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(18.dp)
                    )
                    if (item.durationSec > 0L) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        ) {
                            Text(
                                text = formatDuration(item.durationSec),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0EA5E9).copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Play video", tint = Color(0xFF021626), modifier = Modifier.size(32.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!isVideo) {
                    ArtworkImage(
                        url = item.highResThumbnail,
                        contentDescription = item.title,
                        modifier = Modifier.size(74.dp),
                        shape = if (isArtist) CircleShape else RoundedCornerShape(16.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isCurrent) glass.accentBright else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.subtitle.ifBlank { item.displaySubtitle },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.views.isNotBlank() && !item.subtitle.contains(item.views, ignoreCase = true)) {
                        Text(
                            text = item.views,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.accentBright,
                            maxLines = 1
                        )
                    }
                }
                if (isPlayable && !isVideo) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(glass.accentBright, glass.accent)))
                            .clickable(onClick = onClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Play",
                            tint = Color(0xFF021626),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                } else if (!isPlayable) {
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "Open",
                        tint = glass.accentBright,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoSearchRowCard(
    video: TrackItem,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    LiquidGlassCard(
        shape = RoundedCornerShape(18.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                ArtworkImage(
                    url = video.highResThumbnail,
                    contentDescription = video.title,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(12.dp)
                )
                if (video.isLive) {
                    Surface(
                        color = Color(0xFFEF4444).copy(alpha = 0.94f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                    ) {
                        Text(
                            text = "● LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else if (video.durationSec > 0L) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                    ) {
                        Text(
                            text = formatDuration(video.durationSec),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isCurrent) glass.accentBright else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = video.artist.ifBlank { video.subtitle },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (video.views.isNotBlank()) {
                    Text(
                        text = video.views,
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.accentBright.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }
            IconButton(onClick = onMoreClick) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SearchShimmerSkeleton() {
    val pulse = rememberInfiniteTransition(label = "search_shimmer")
    val alpha by pulse.animateFloat(
        initialValue = 0.10f,
        targetValue = 0.24f,
        animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Reverse),
        label = "shimmer_alpha"
    )
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero card skeleton
        LiquidGlassCard(shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF7DD3FC).copy(alpha = alpha)))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.fillMaxWidth(0.75f).height(18.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = alpha)))
                    Box(modifier = Modifier.fillMaxWidth(0.50f).height(13.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFBAE6FD).copy(alpha = alpha)))
                }
                Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF38BDF8).copy(alpha = alpha)))
            }
        }
        // Track row skeletons
        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(5) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF7DD3FC).copy(alpha = alpha)))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.fillMaxWidth(0.68f).height(14.dp).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = alpha)))
                            Box(modifier = Modifier.fillMaxWidth(0.42f).height(11.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFBAE6FD).copy(alpha = alpha)))
                        }
                    }
                }
            }
        }
    }
}
