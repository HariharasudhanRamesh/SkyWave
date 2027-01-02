package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.SkyWaveAiEngine
import com.example.ui.theme.LocalSkyWaveGlass
import kotlinx.coroutines.launch

private data class ChatEntry(
    val id: Int,
    val fromUser: Boolean,
    val text: String,
    val langLabel: String = "",
    val actions: List<SkyWaveAiEngine.AiQuickAction> = emptyList()
)

private val QUICK_PROMPTS = listOf(
    "Fix stream issue",
    "What song is playing?",
    "My stats & top genre",
    "Late night chill mix",
    "Workout energy mix",
    "Cloud backup status",
    "How do widgets work?"
)

/**
 * Global glowing Liquid Glass AI Music Assistant (v4.5.3):
 *  - Voice Input Mic (auto language detect across Tamil, Tanglish, Hindi, Telugu, Malayalam, Kannada & English)
 *  - Replies directly in the user's detected language
 *  - Real Self-Healing Auto-Fix execution (clears stale caches, refreshes InnerTube config, reloads fresh HD stream)
 */
@Composable
fun SkyWaveAiAssistantSheet(
    appContext: SkyWaveAiEngine.AiAppContext,
    onAction: (SkyWaveAiEngine.AiQuickAction) -> Unit,
    onRunAutoFix: (suspend () -> List<String>)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf("") }
    var detectedBadge by remember { mutableStateOf("Auto-Lang") }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    val messages = remember {
        mutableStateListOf(
            ChatEntry(
                id = 0,
                fromUser = false,
                text = "Hi! I'm SkyWave AI ✨ Tap the Mic to speak or type in Tamil, Tanglish, Hindi, Telugu, Malayalam, Kannada or English — I reply in your language and can auto-fix app or streaming issues right here!",
                actions = listOf(
                    SkyWaveAiEngine.AiQuickAction("Auto-Fix App", SkyWaveAiEngine.AiActionType.AUTO_FIX_APP),
                    SkyWaveAiEngine.AiQuickAction("My Stats", SkyWaveAiEngine.AiActionType.OPEN_STATS),
                    SkyWaveAiEngine.AiQuickAction("Focus Mix", SkyWaveAiEngine.AiActionType.GENERATE_MOOD, com.example.data.AiMoodPreset.DEEP_FOCUS.name)
                )
            )
        )
    }

    val pulse = rememberInfiniteTransition(label = "ai_orb_pulse")
    val orbScale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Reverse),
        label = "ai_orb_scale"
    )

    val triggerSelfHeal: () -> Unit = {
        if (onRunAutoFix != null) {
            scope.launch {
                val steps = onRunAutoFix()
                val report = buildString {
                    appendLine("✅ Auto-Fix completed!")
                    steps.forEach { appendLine("• $it") }
                }.trimEnd()
                messages.add(ChatEntry(id = messages.size, fromUser = false, text = report, langLabel = detectedBadge))
            }
        }
    }

    val sendMessage: (String) -> Unit = { raw ->
        val clean = raw.trim()
        if (clean.isNotEmpty()) {
            messages.add(ChatEntry(id = messages.size, fromUser = true, text = clean))
            val ans = SkyWaveAiEngine.answerQuestion(clean, appContext)
            detectedBadge = ans.detectedLang.label
            messages.add(
                ChatEntry(
                    id = messages.size,
                    fromUser = false,
                    text = ans.text,
                    langLabel = ans.detectedLang.label,
                    actions = ans.actions
                )
            )
            // Automatically run real self-healing repair when user reports a bug / stream issue!
            if (ans.actions.any { it.type == SkyWaveAiEngine.AiActionType.AUTO_FIX_APP }) {
                triggerSelfHeal()
            }
            input = ""
        }
    }

    val startVoiceCapture: () -> Unit = {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            voiceStatus = "Speech recognition unavailable on this device"
            isListening = false
        } else {
            runCatching { speechRecognizer?.destroy() }
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = sr
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    voiceStatus = "Listening… speak in any language!"
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListening = false
                    voiceStatus = "Processing voice…"
                }
                override fun onError(error: Int) {
                    isListening = false
                    voiceStatus = "Didn't catch that — tap Mic to try again"
                }
                override fun onResults(results: Bundle?) {
                    isListening = false
                    voiceStatus = ""
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                    if (spoken.isNotEmpty()) {
                        sendMessage(spoken)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val part = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                    if (part.isNotEmpty()) input = part
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val recIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(
                    "android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES",
                    arrayOf("ta-IN", "hi-IN", "te-IN", "ml-IN", "kn-IN", "en-IN", "en-US")
                )
            }
            sr.startListening(recIntent)
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceCapture()
        else voiceStatus = "Allow Microphone permission for AI voice input"
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { speechRecognizer?.destroy() } }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LiquidGlassDialog(onDismiss = {
        runCatching { speechRecognizer?.stopListening(); speechRecognizer?.cancel() }
        onDismiss()
    }) {
        // Glowing AI Header with Live Detected Language Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .scale(orbScale)
                    .shadow(12.dp, CircleShape, ambientColor = Color(0xFF34D399), spotColor = glass.accentBright)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF34D399), glass.accentBright, Color(0xFF818CF8))))
                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFF021626), modifier = Modifier.size(19.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "SkyWave AI",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Surface(
                        color = Color(0xFF10B981).copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.65.dp, Color(0xFF34D399).copy(alpha = 0.65f))
                    ) {
                        Text(
                            detectedBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF6EE7B7),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    if (voiceStatus.isNotBlank()) voiceStatus else "Voice • Auto-Language • Self-Healing Fixes",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isListening) Color(0xFF34D399) else Color(0xFFBAE6FD),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = {
                    runCatching { speechRecognizer?.stopListening(); speechRecognizer?.cancel() }
                    onDismiss()
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close AI", tint = Color(0xFFBAE6FD), modifier = Modifier.size(18.dp))
            }
        }

        // Quick-ask suggestion pills
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(QUICK_PROMPTS) { prompt ->
                Surface(
                    onClick = { sendMessage(prompt) },
                    shape = RoundedCornerShape(50),
                    color = glass.accent.copy(alpha = 0.18f),
                    border = BorderStroke(0.75.dp, glass.accentBright.copy(alpha = 0.45f))
                ) {
                    Text(
                        prompt,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFE0F2FE),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1
                    )
                }
            }
        }

        // Chat stream
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 285.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.fromUser) Alignment.End else Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(
                                RoundedCornerShape(
                                    topStart = 14.dp,
                                    topEnd = 14.dp,
                                    bottomStart = if (msg.fromUser) 14.dp else 4.dp,
                                    bottomEnd = if (msg.fromUser) 4.dp else 14.dp
                                )
                            )
                            .background(
                                if (msg.fromUser) {
                                    Brush.horizontalGradient(listOf(glass.accent, glass.accentBright))
                                } else {
                                    Brush.linearGradient(listOf(Color(0xFF0E2947).copy(alpha = 0.92f), Color(0xFF10203F).copy(alpha = 0.88f)))
                                }
                            )
                            .border(
                                0.7.dp,
                                if (msg.fromUser) Color.White.copy(alpha = 0.45f) else Color(0xFF34D399).copy(alpha = 0.35f),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 11.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (msg.fromUser) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (msg.fromUser) Color(0xFF021626) else Color(0xFFEFF6FF)
                        )
                    }
                    if (msg.actions.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(msg.actions) { act ->
                                Surface(
                                    onClick = {
                                        if (act.type == SkyWaveAiEngine.AiActionType.AUTO_FIX_APP) {
                                            triggerSelfHeal()
                                        } else {
                                            onAction(act)
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF10B981).copy(alpha = 0.22f),
                                    border = BorderStroke(0.75.dp, Color(0xFF34D399).copy(alpha = 0.65f))
                                ) {
                                    Text(
                                        text = act.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF6EE7B7),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer Row: Text field + Glowing Mic Voice Input + Send Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Speak or type any language…", style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { sendMessage(input) }),
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF071D34),
                    unfocusedContainerColor = Color(0xFF061729),
                    focusedBorderColor = Color(0xFF34D399),
                    unfocusedBorderColor = glass.glassBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.weight(1f).height(46.dp)
            )
            // Glowing Voice Input Mic Button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .scale(if (isListening) orbScale else 1f)
                    .shadow(if (isListening) 14.dp else 6.dp, CircleShape, ambientColor = Color(0xFF34D399), spotColor = glass.accentBright)
                    .clip(CircleShape)
                    .background(
                        if (isListening) Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFF97316)))
                        else Brush.linearGradient(listOf(Color(0xFF143A60), Color(0xFF0B2542)))
                    )
                    .border(1.dp, if (isListening) Color.White else Color(0xFF34D399).copy(alpha = 0.7f), CircleShape)
                    .clickable {
                        if (isListening) {
                            runCatching { speechRecognizer?.stopListening() }
                            isListening = false
                            voiceStatus = ""
                        } else {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) startVoiceCapture()
                            else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Voice input (auto language)",
                    tint = if (isListening) Color.White else Color(0xFF6EE7B7),
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(8.dp, CircleShape, ambientColor = Color(0xFF34D399), spotColor = glass.accentBright)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF34D399), glass.accentBright)))
                    .clickable(enabled = input.isNotBlank()) { sendMessage(input) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color(0xFF021626), modifier = Modifier.size(18.dp))
            }
        }
    }
}
