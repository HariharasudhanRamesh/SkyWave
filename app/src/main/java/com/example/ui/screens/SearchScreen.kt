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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.model.SearchFilter
import com.example.model.TrackItem
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.TrackRowItem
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
    results: List<TrackItem>,
    isSearching: Boolean,
    errorMessage: String?,
    currentTrackId: String?,
    isPlaying: Boolean,
    bottomPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onClearRecentSearches: () -> Unit = {},
    onFilterChange: (SearchFilter) -> Unit,
    onItemClick: (TrackItem, List<TrackItem>) -> Unit,
    onItemMoreClick: (TrackItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val strings = LocalSkyWaveStrings.current
    val keyboard = LocalSoftwareKeyboardController.current

    var selectedVoiceLang by remember { mutableStateOf(VOICE_LANGUAGES.first()) }
    var showVoiceDialog by remember { mutableStateOf(false) }
    var showIdentifyDialog by remember { mutableStateOf(false) }
    var identifyTranscript by remember { mutableStateOf("") }
    var identifyStatus by remember { mutableStateOf("Tap Start to listen to a playing song or sing lyrics") }
    var isListeningIdentify by remember { mutableStateOf(false) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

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

    val launchVoiceIntent: (VoiceLangOption) -> Unit = { langOpt ->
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
        if (granted) {
            startIdentifyListening()
        } else {
            identifyStatus = "Microphone permission is required to listen and identify songs."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { speechRecognizer?.destroy() }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.search,
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(strings.searchPlaceholder) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = glass.accent)
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("clear_search_button")
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { showVoiceDialog = true },
                            modifier = Modifier.testTag("voice_search_button")
                        ) {
                            Icon(
                                Icons.Filled.Mic,
                                contentDescription = "Voice search (all languages)",
                                tint = glass.accentBright
                            )
                        }
                        IconButton(
                            onClick = {
                                showIdentifyDialog = true
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    startIdentifyListening()
                                } else {
                                    recordAudioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.testTag("identify_song_button")
                        ) {
                            Icon(
                                Icons.Filled.GraphicEq,
                                contentDescription = "Identify playing song",
                                tint = Color(0xFF34D399)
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
                    .testTag("search_input")
            )
        }

        // Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            items(SearchFilter.entries) { filter ->
                GlassFilterChip(
                    label = filter.label,
                    selected = filter == activeFilter,
                    onClick = { onFilterChange(filter) },
                    modifier = Modifier.testTag("search_filter_${filter.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 4.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Autocomplete suggestions when typing
            if (suggestions.isNotEmpty() && results.isEmpty() && !isSearching) {
                items(suggestions) { s ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                keyboard?.hide()
                                onSearchSubmit(s)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = glass.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = s,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Filled.NorthWest, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Loading
            if (isSearching) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = glass.accent)
                    }
                }
            }

            // Error message
            if (errorMessage != null && !isSearching && results.isEmpty()) {
                item {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            // Idle State: Recent Searches (capped at 10) + 2-Column Sky-Tinted Mood Browse Grid
            if (query.isBlank() && results.isEmpty() && !isSearching) {
                if (recentSearches.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.History, contentDescription = null, tint = glass.accent, modifier = Modifier.size(16.dp))
                                    Text("Recent Searches", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                TextButton(onClick = onClearRecentSearches) {
                                    Text("Clear", color = glass.accent)
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(recentSearches.take(10)) { q ->
                                    GlassFilterChip(
                                        label = q,
                                        selected = false,
                                        onClick = { onSearchSubmit(q) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Browse Moods & Genres",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                items(DEFAULT_MOOD_CATEGORIES.chunked(2)) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { cat ->
                            val tileColor = Color(cat.accentHex)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                tileColor.copy(alpha = 0.85f),
                                                tileColor.copy(alpha = 0.36f)
                                            )
                                        )
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                                    .clickable {
                                        keyboard?.hide()
                                        onSearchSubmit(cat.query)
                                    }
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = cat.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.align(Alignment.TopStart)
                                )
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.38f),
                                    modifier = Modifier.size(28.dp).align(Alignment.BottomEnd)
                                )
                            }
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Live Search Results inside frosted glass card grouping
            if (results.isNotEmpty()) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            results.forEach { item ->
                                TrackRowItem(
                                    track = item,
                                    isCurrent = item.id == currentTrackId,
                                    isPlaying = isPlaying,
                                    onClick = { onItemClick(item, results) },
                                    onMoreClick = { onItemMoreClick(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVoiceDialog) {
        AlertDialog(
            onDismissRequest = { showVoiceDialog = false },
            containerColor = if (glass.isDark) Color(0xFF0A1F38) else Color(0xFFF0F9FF),
            shape = RoundedCornerShape(26.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = glass.accentBright)
                    Text("Voice Search", fontWeight = FontWeight.ExtraBold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Pick a language (or Auto) and speak any song title, artist, or lyric:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VOICE_LANGUAGES) { opt ->
                            GlassFilterChip(
                                label = opt.label,
                                selected = opt == selectedVoiceLang,
                                onClick = { selectedVoiceLang = opt }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showVoiceDialog = false
                        launchVoiceIntent(selectedVoiceLang)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accentBright),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = Color(0xFF021626), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Speak Now", color = Color(0xFF021626), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showVoiceDialog = false }) {
                    Text("Cancel", color = glass.accentBright)
                }
            }
        )
    }

    if (showIdentifyDialog) {
        val pulseTransition = rememberInfiniteTransition(label = "sonar_pulse")
        val ringScale by pulseTransition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.25f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
            label = "sonar_scale"
        )
        AlertDialog(
            onDismissRequest = {
                runCatching { speechRecognizer?.stopListening(); speechRecognizer?.cancel() }
                isListeningIdentify = false
                showIdentifyDialog = false
            },
            containerColor = if (glass.isDark) Color(0xFF0A1F38) else Color(0xFFF0F9FF),
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    "Identify Song",
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .scale(if (isListeningIdentify) ringScale else 1f)
                                .clip(CircleShape)
                                .background(Color(0xFF34D399).copy(alpha = if (isListeningIdentify) 0.24f else 0.12f))
                                .border(1.5.dp, Color(0xFF34D399).copy(alpha = 0.5f), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF34D399))))
                                .clickable {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) startIdentifyListening()
                                    else recordAudioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.GraphicEq,
                                contentDescription = "Listen",
                                tint = Color(0xFF021626),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Text(
                        text = if (identifyTranscript.isNotBlank()) "\"$identifyTranscript\"" else identifyStatus,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (identifyTranscript.isNotBlank()) FontWeight.Bold else FontWeight.Normal
                        ),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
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
                }
            },
            confirmButton = {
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
                        Text("Find Song", color = Color(0xFF021626), fontWeight = FontWeight.Bold)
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
                        Text(if (isListeningIdentify) "Listening…" else "Listen Again", color = Color(0xFF02200D), fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    runCatching { speechRecognizer?.stopListening(); speechRecognizer?.cancel() }
                    isListeningIdentify = false
                    showIdentifyDialog = false
                }) {
                    Text("Close", color = glass.accentBright)
                }
            }
        )
    }
}
