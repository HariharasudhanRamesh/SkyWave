package com.example.ui.screens

import android.util.Patterns
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.SupabaseAuthSession
import com.example.data.remote.SupabaseClient
import com.example.ui.theme.LocalSkyWaveGlass
import kotlinx.coroutines.launch

/**
 * Glowing Sky Blue Liquid Glass Login & Create Account screen powered by Supabase Email/Password Auth.
 */
@Composable
fun AuthScreen(
    supabaseClient: SupabaseClient,
    onAuthenticated: (SupabaseAuthSession) -> Unit,
    onContinueAsGuest: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var isSignUpMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showResendVerify by remember { mutableStateOf(false) }

    fun submitAuth() {
        if (isLoading) return
        val trimmed = email.trim().replace("\n", "").replace("\r", "")
        if (!SupabaseClient.isValidEmail(trimmed)) {
            errorMessage = "Please enter a valid email address."
            return
        }
        if (password.length < 6) {
            errorMessage = "Password must be at least 6 characters."
            return
        }
        focusManager.clearFocus()
        isLoading = true
        errorMessage = null
        infoMessage = null
        showResendVerify = false
        scope.launch {
            if (isSignUpMode) {
                supabaseClient.signUpWithPassword(trimmed, password)
                    .onSuccess { session ->
                        isLoading = false
                        if (session != null) {
                            onAuthenticated(session)
                        } else {
                            infoMessage = "Account created! Check your email to verify, then sign in."
                            isSignUpMode = false
                            showResendVerify = true
                        }
                    }
                    .onFailure { e ->
                        isLoading = false
                        errorMessage = e.localizedMessage ?: "Sign-up failed"
                    }
            } else {
                supabaseClient.signInWithPassword(trimmed, password)
                    .onSuccess { session ->
                        isLoading = false
                        onAuthenticated(session)
                    }
                    .onFailure { e ->
                        isLoading = false
                        val msg = e.localizedMessage ?: "Sign-in failed"
                        errorMessage = msg
                        if (msg.contains("verify your email", ignoreCase = true)) {
                            showResendVerify = true
                        }
                    }
            }
        }
    }

    val cardShape = RoundedCornerShape(32.dp)
    val inputShape = RoundedCornerShape(18.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF020814), Color(0xFF061B33), Color(0xFF030C1A))
                )
            )
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        // Static GPU-cached Sky Blue & Cyan aurora orbs (zero per-frame redraw jank while typing!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0EA5E9).copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.20f),
                    radius = size.width * 0.72f
                ),
                center = Offset(size.width * 0.22f, size.height * 0.20f),
                radius = size.width * 0.72f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF22D3EE).copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.84f, size.height * 0.74f),
                    radius = size.width * 0.78f
                ),
                center = Offset(size.width * 0.84f, size.height * 0.74f),
                radius = size.width * 0.78f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.46f),
                    radius = size.width * 0.6f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.46f),
                radius = size.width * 0.6f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Multi-layered Sky Blue Liquid Glass Auth Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0E2947).copy(alpha = 0.78f),
                                Color(0xFF071628).copy(alpha = 0.88f)
                            )
                        )
                    )
                    .border(
                        width = 1.25.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.48f),
                                Color(0xFF7DD3FC).copy(alpha = 0.50f),
                                Color(0xFF38BDF8).copy(alpha = 0.18f),
                                Color(0xFFA78BFA).copy(alpha = 0.28f),
                                Color(0xFF7DD3FC).copy(alpha = 0.35f)
                            )
                        ),
                        shape = cardShape
                    )
            ) {
                // Top specular glass gleam strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.58f), Color(0xFF7DD3FC).copy(alpha = 0.45f), Color.Transparent)
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    // Glowing Halo Emblem
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFF38BDF8).copy(alpha = 0.34f), Color(0xFF061B33).copy(alpha = 0.7f))
                                )
                            )
                            .border(
                                1.5.dp,
                                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.6f), glass.accentBright, glass.accent.copy(alpha = 0.3f))),
                                RoundedCornerShape(26.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_skywave_fg),
                            contentDescription = "SkyWave Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                    }

                    Text(
                        text = if (isSignUpMode) "Create Account" else "Welcome to SkyWave",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFFF8FAFC),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isSignUpMode) "Sync playlists, likes & history with Supabase Cloud"
                        else "Sign in to sync your library across devices",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFBAE6FD),
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(2.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; errorMessage = null; infoMessage = null },
                        label = { Text("Email address", color = Color(0xFFBAE6FD)) },
                        placeholder = { Text("you@example.com", color = Color(0xFF7FA6C8)) },
                        leadingIcon = { Icon(Icons.Filled.Email, null, tint = Color(0xFF7DD3FC)) },
                        singleLine = true,
                        shape = inputShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF0A223D).copy(alpha = 0.76f),
                            unfocusedContainerColor = Color(0xFF081B30).copy(alpha = 0.62f),
                            focusedBorderColor = Color(0xFF7DD3FC),
                            unfocusedBorderColor = Color(0xFF7DD3FC).copy(alpha = 0.28f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color(0xFFF0F9FF),
                            cursorColor = Color(0xFF7DD3FC),
                            focusedLabelColor = Color(0xFF7DD3FC),
                            unfocusedLabelColor = Color(0xFFBAE6FD)
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                            autoCorrectEnabled = false
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMessage = null; infoMessage = null },
                        label = { Text("Password", color = Color(0xFFBAE6FD)) },
                        placeholder = { Text("Minimum 6 characters", color = Color(0xFF7FA6C8)) },
                        leadingIcon = { Icon(Icons.Filled.Lock, null, tint = Color(0xFF7DD3FC)) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle password visibility",
                                    tint = Color(0xFFBAE6FD)
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        shape = inputShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF0A223D).copy(alpha = 0.76f),
                            unfocusedContainerColor = Color(0xFF081B30).copy(alpha = 0.62f),
                            focusedBorderColor = Color(0xFF7DD3FC),
                            unfocusedBorderColor = Color(0xFF7DD3FC).copy(alpha = 0.28f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color(0xFFF0F9FF),
                            cursorColor = Color(0xFF7DD3FC),
                            focusedLabelColor = Color(0xFF7DD3FC),
                            unfocusedLabelColor = Color(0xFFBAE6FD)
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                            autoCorrectEnabled = false
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { submitAuth() }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    errorMessage?.let {
                        Surface(
                            color = Color(0xFFFB7185).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFECDD3),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    infoMessage?.let {
                        Surface(
                            color = Color(0xFF34D399).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFA7F3D0),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // Luminous Sky Blue Gradient Sign In Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF0EA5E9), Color(0xFF38BDF8), Color(0xFF7DD3FC))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(50))
                    ) {
                        Button(
                            onClick = { submitAuth() },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFF021626), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = if (isSignUpMode) "Create Account" else "Sign In",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFF021626)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!isSignUpMode) {
                            TextButton(
                                enabled = !isLoading,
                                onClick = {
                                    val trimmed = email.trim()
                                    if (!SupabaseClient.isValidEmail(trimmed)) {
                                        errorMessage = "Enter your email above to receive a reset link."
                                        return@TextButton
                                    }
                                    isLoading = true
                                    errorMessage = null
                                    infoMessage = null
                                    scope.launch {
                                        supabaseClient.resetPasswordForEmail(trimmed)
                                            .onSuccess {
                                                isLoading = false
                                                infoMessage = "Password reset link sent to $trimmed."
                                            }
                                            .onFailure { e ->
                                                isLoading = false
                                                errorMessage = e.localizedMessage ?: "Could not send reset email."
                                            }
                                    }
                                }
                            ) {
                                Text("Forgot Password?", style = MaterialTheme.typography.labelSmall, color = Color(0xFFBAE6FD))
                            }
                        }
                        if (showResendVerify) {
                            TextButton(
                                enabled = !isLoading,
                                onClick = {
                                    val trimmed = email.trim()
                                    if (!SupabaseClient.isValidEmail(trimmed)) {
                                        errorMessage = "Enter your email above to resend verification."
                                        return@TextButton
                                    }
                                    isLoading = true
                                    errorMessage = null
                                    scope.launch {
                                        supabaseClient.resendConfirmationEmail(trimmed)
                                            .onSuccess {
                                                isLoading = false
                                                infoMessage = "Verification email resent to $trimmed."
                                            }
                                            .onFailure { e ->
                                                isLoading = false
                                                errorMessage = e.localizedMessage ?: "Could not resend email."
                                            }
                                    }
                                }
                            ) {
                                Text("Resend Email", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6EE7B7))
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isSignUpMode) "Already have an account?" else "New to SkyWave?",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCFE8FF)
                        )
                        TextButton(onClick = { isSignUpMode = !isSignUpMode; errorMessage = null; infoMessage = null }) {
                            Text(
                                text = if (isSignUpMode) "Sign In" else "Create Account",
                                color = Color(0xFF7DD3FC),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Surface(
                        onClick = onContinueAsGuest,
                        color = Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBAE6FD).copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "Continue as Guest",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFFE0F2FE),
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
