package com.example.ui.screens

import android.util.Patterns
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.SupabaseAuthSession
import com.example.data.remote.SupabaseClient
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalSkyWaveGlass
import kotlinx.coroutines.launch

/**
 * Clean Liquid Glass Login & Create Account screen powered by Supabase Email/Password Auth.
 */
@Composable
fun AuthScreen(
    supabaseClient: SupabaseClient,
    onAuthenticated: (SupabaseAuthSession) -> Unit,
    onContinueAsGuest: () -> Unit
) {
    val glass = LocalSkyWaveGlass.current
    val scope = rememberCoroutineScope()

    var isSignUpMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF040916), Color(0xFF082038), Color(0xFF040916))
                )
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_skywave_fg),
                    contentDescription = "SkyWave Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(18.dp))
                )
                Text(
                    text = if (isSignUpMode) "Create Account" else "Welcome to SkyWave",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = if (isSignUpMode) "Sync favorites & playlists with Supabase Cloud"
                    else "Sign in to sync your library across devices",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMessage = null; infoMessage = null },
                    label = { Text("Email address") },
                    leadingIcon = { Icon(Icons.Filled.Email, null, tint = glass.accent) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMessage = null; infoMessage = null },
                    label = { Text("Password") },
                    leadingIcon = { Icon(Icons.Filled.Lock, null, tint = glass.accent) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle password visibility"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                errorMessage?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
                infoMessage?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = Color(0xFF34D399))
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = {
                        val trimmed = email.trim()
                        if (!Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
                            errorMessage = "Please enter a valid email address."
                            return@Button
                        }
                        if (password.length < 6) {
                            errorMessage = "Password must be at least 6 characters."
                            return@Button
                        }
                        isLoading = true
                        errorMessage = null
                        infoMessage = null
                        scope.launch {
                            if (isSignUpMode) {
                                supabaseClient.signUpWithPassword(trimmed, password)
                                    .onSuccess { session ->
                                        isLoading = false
                                        if (session != null) {
                                            onAuthenticated(session)
                                        } else {
                                            infoMessage = "Account created! Check your email to confirm, then sign in."
                                            isSignUpMode = false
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
                                        errorMessage = e.localizedMessage ?: "Sign-in failed"
                                    }
                            }
                        }
                    },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFF031926), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = if (isSignUpMode) "Create Account" else "Sign In",
                        color = Color(0xFF031926),
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isSignUpMode) "Already have an account?" else "New to SkyWave?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { isSignUpMode = !isSignUpMode; errorMessage = null; infoMessage = null }) {
                        Text(
                            text = if (isSignUpMode) "Sign In" else "Create Account",
                            color = glass.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                TextButton(onClick = onContinueAsGuest) {
                    Text("Continue as Guest", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
