package com.example.ui.components

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.MainActivity
import com.example.R
import com.example.data.remote.SupabaseReleaseInfo
import com.example.ui.theme.LocalSkyWaveGlass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

object UpdateNotificationHelper {
    private const val CHANNEL_UPDATES_ID = "skywave_updates_channel"
    private const val UPDATE_NOTIFICATION_ID = 4299

    /**
     * Strips raw markdown tokens (headings, bold, italics, inline code, link syntax)
     * so release_notes always render cleanly inside the In-App Update Popup and notification.
     */
    fun formatCleanReleaseNotes(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(Regex("(?m)^\\s*#{1,6}\\s*"), "")
            .replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1")
            .replace(Regex("[*_`~]+"), "")
            .replace(Regex("(?m)^\\s*[-*]\\s+"), "• ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    fun showUpdateNotification(context: Context, release: SupabaseReleaseInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_UPDATES_ID,
                "SkyWave Updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when a new SkyWave APK version is available"
            }
            manager?.createNotificationChannel(channel)
        }

        // Open SkyWave in-app so user sees the seamless In-App Update Popup instead of leaving to a browser
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("Update Available! (${release.versionName})")
            .setContentText("Tap to open SkyWave and install the update in-app.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    formatCleanReleaseNotes(release.releaseNotes)
                        .ifBlank { "A new version of SkyWave is ready to install." }
                )
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setColor(0xFF0EA5E9.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(UPDATE_NOTIFICATION_ID, notification)
        }
    }

    fun cleanupOldApks(context: Context) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates")
            if (updatesDir.exists()) {
                updatesDir.listFiles()?.forEach { file ->
                    if (file.name.endsWith(".apk")) file.delete()
                }
            }
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Boolean> = runCatching {
        if (!apkFile.exists() || apkFile.length() < 500_000L) {
            error("Downloaded APK is incomplete or corrupted.")
        }
        // Android 8.0+ requires "Install unknown apps" permission before launching package installer
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return@runCatching false // Permission settings opened; user taps "Install Now" after granting
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
        true
    }

    suspend fun downloadApkToCache(
        context: Context,
        url: String,
        onCallCreated: (Call) -> Unit,
        onProgress: (fraction: Float, downloadedMb: Float, totalMb: Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        var apkFile: File? = null
        try {
            cleanupOldApks(context)
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(updatesDir, "SkyWave-update.apk")
            apkFile = target

            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(90, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()

            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "SkyWave-InApp-Updater")
                .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                .build()

            val call = client.newCall(req)
            onCallCreated(call)

            call.execute().use { resp ->
                if (!resp.isSuccessful) error("Download failed (HTTP ${resp.code})")
                val body = resp.body ?: error("Empty download response")
                val totalBytes = body.contentLength()
                val totalMb = if (totalBytes > 0) totalBytes / (1024f * 1024f) else 0f

                body.byteStream().use { input ->
                    FileOutputStream(target).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var copied = 0L
                        var lastReport = 0L
                        while (true) {
                            val n = input.read(buffer)
                            if (n == -1) break
                            output.write(buffer, 0, n)
                            copied += n
                            val now = System.currentTimeMillis()
                            if (now - lastReport > 100L || copied == totalBytes) {
                                lastReport = now
                                val dlMb = copied / (1024f * 1024f)
                                val frac = if (totalBytes > 0) (copied.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else -1f
                                withContext(Dispatchers.Main) { onProgress(frac, dlMb, totalMb) }
                            }
                        }
                    }
                }
                if (totalBytes > 0 && target.length() != totalBytes) {
                    target.delete()
                    error("APK download incomplete. Please retry.")
                }
            }
            Result.success(target)
        } catch (ce: CancellationException) {
            apkFile?.delete()
            throw ce
        } catch (e: Throwable) {
            apkFile?.delete()
            Result.failure(e)
        }
    }
}

@Composable
fun AppUpdateAvailableSheet(
    release: SupabaseReleaseInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val scope = rememberCoroutineScope()

    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var activeCall by remember { mutableStateOf<Call?>(null) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var needsInstallPerm by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var downloadedMb by remember { mutableFloatStateOf(0f) }
    var totalMb by remember { mutableFloatStateOf(0f) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun cancelDownload() {
        activeCall?.cancel()
        downloadJob?.cancel()
        activeCall = null
        downloadJob = null
        isDownloading = false
        progress = 0f
        downloadedMb = 0f
        UpdateNotificationHelper.cleanupOldApks(context)
    }

    LiquidGlassModalSheet(
        onDismiss = {
            if (!release.forceUpdate && !isDownloading) onDismiss()
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    tint = glass.accent,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Update Available!",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${release.versionName} • Build ${release.versionCode}",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.accent
                    )
                }
            }

            if (release.releaseNotes.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(glass.accent.copy(alpha = 0.08f))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "What's New / Reason for Update",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = glass.accent
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = UpdateNotificationHelper.formatCleanReleaseNotes(release.releaseNotes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            }

            if (isDownloading) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (progress >= 0f) {
                        LinearProgressIndicator(
                            progress = { progress },
                            color = glass.accent,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        LinearProgressIndicator(
                            color = glass.accent,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                        )
                    }
                    val statusText = if (totalMb > 0f) {
                        String.format(Locale.US, "Downloading inside app… %.1f / %.1f MB (%d%%)", downloadedMb, totalMb, (progress * 100).toInt())
                    } else {
                        String.format(Locale.US, "Downloading inside app… %.1f MB", downloadedMb)
                    }
                    Text(statusText, style = MaterialTheme.typography.labelSmall, color = glass.accent)
                }
            }

            if (needsInstallPerm) {
                Text(
                    text = "Allow \"Install unknown apps\" for SkyWave in Settings, then return and tap Install Now.",
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.accent
                )
            }

            errorMsg?.let { err ->
                Text(
                    text = "$err — tap Retry to download again.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isDownloading) {
                    OutlinedButton(
                        onClick = { cancelDownload() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.error)
                    }
                } else if (!release.forceUpdate) {
                    OutlinedButton(
                        onClick = {
                            UpdateNotificationHelper.cleanupOldApks(context)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Later", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Button(
                    onClick = {
                        // If already downloaded (e.g., returning from "Install unknown apps" permission screen)
                        val readyFile = downloadedApk?.takeIf { it.exists() && it.length() > 500_000L }
                        if (readyFile != null) {
                            UpdateNotificationHelper.launchApkInstaller(context, readyFile)
                                .onSuccess { launched ->
                                    needsInstallPerm = !launched
                                    if (!launched) {
                                        Toast.makeText(context, "Please allow Install unknown apps, then tap Install Now", Toast.LENGTH_LONG).show()
                                    }
                                }
                                .onFailure { e ->
                                    errorMsg = e.localizedMessage ?: "Install failed"
                                }
                            return@Button
                        }

                        isDownloading = true
                        errorMsg = null
                        needsInstallPerm = false
                        downloadJob = scope.launch {
                            UpdateNotificationHelper.downloadApkToCache(
                                context = context,
                                url = release.downloadUrl,
                                onCallCreated = { activeCall = it },
                                onProgress = { frac, dl, tot ->
                                    progress = frac
                                    downloadedMb = dl
                                    totalMb = tot
                                }
                            ).onSuccess { apkFile ->
                                isDownloading = false
                                activeCall = null
                                downloadedApk = apkFile
                                UpdateNotificationHelper.launchApkInstaller(context, apkFile)
                                    .onSuccess { launched ->
                                        needsInstallPerm = !launched
                                        if (!launched) {
                                            Toast.makeText(context, "Enable Install unknown apps, then tap Install Now", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                    .onFailure { e ->
                                        errorMsg = e.localizedMessage ?: "Could not launch installer"
                                    }
                            }.onFailure { e ->
                                isDownloading = false
                                activeCall = null
                                errorMsg = e.localizedMessage ?: "Download failed"
                            }
                        }
                    },
                    enabled = !isDownloading,
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = when {
                            isDownloading -> "Downloading…"
                            downloadedApk?.exists() == true -> "Install Now"
                            errorMsg != null -> "Retry"
                            else -> "Update Now"
                        },
                        color = Color(0xFF031926),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
