package com.example.ui.components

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SkyWaveAiEngine
import com.example.ui.theme.LocalSkyWaveGlass

private data class ChatEntry(
    val id: Int,
    val fromUser: Boolean,
    val text: String,
    val actions: List<SkyWaveAiEngine.AiQuickAction> = emptyList()
)

private val QUICK_PROMPTS = listOf(
    "What song is playing?",
    "Fix stream issue",
    "My stats & top genre",
    "Late night chill mix",
    "Workout energy mix",
    "Cloud backup status",
    "How do widgets work?"
)

/**
 * Global glowing Liquid Glass AI Music Assistant accessible from every screen in SkyWave v4.5.2.
 * Answers questions about live playback, stats, playlists, mood mixes, streaming fixes, backup,
 * and troubleshooting — offline-instant with zero API keys required.
 */
@Composable
fun SkyWaveAiAssistantSheet(
    appContext: SkyWaveAiEngine.AiAppContext,
    onAction: (SkyWaveAiEngine.AiQuickAction) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    val messages = remember {
        mutableStateListOf(
            ChatEntry(
                id = 0,
                fromUser = false,
                text = "Hi! I'm SkyWave AI ✨ Ask me about any song, your listening stats, mood playlists, streaming fixes, cloud backup, widgets, or tell me what vibe you want!",
                actions = listOf(
                    SkyWaveAiEngine.AiQuickAction("My Stats", SkyWaveAiEngine.AiActionType.OPEN_STATS),
                    SkyWaveAiEngine.AiQuickAction("Fix Stream", SkyWaveAiEngine.AiActionType.RELOAD_STREAM),
                    SkyWaveAiEngine.AiQuickAction("Focus Mix", SkyWaveAiEngine.AiActionType.GENERATE_MOOD, com.example.data.AiMoodPreset.DEEP_FOCUS.name)
                )
            )
        )
    }

    val pulse = rememberInfiniteTransition(label = "ai_orb_pulse")
    val orbScale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "ai_orb_scale"
    )

    val sendMessage: (String) -> Unit = { raw ->
        val clean = raw.trim()
        if (clean.isNotEmpty()) {
            messages.add(ChatEntry(id = messages.size, fromUser = true, text = clean))
            val ans = SkyWaveAiEngine.answerQuestion(clean, appContext)
            messages.add(ChatEntry(id = messages.size, fromUser = false, text = ans.text, actions = ans.actions))
            input = ""
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LiquidGlassDialog(onDismiss = onDismiss) {
        // Glowing AI Header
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
                Text(
                    "SkyWave AI",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
                Text(
                    "Instant offline assistant • Live app context",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF6EE7B7)
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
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
            modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 300.dp),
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
                                    onClick = { onAction(act) },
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

        // Composer Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask SkyWave AI anything…", style = MaterialTheme.typography.bodySmall) },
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
            Box(
                modifier = Modifier
                    .size(42.dp)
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
