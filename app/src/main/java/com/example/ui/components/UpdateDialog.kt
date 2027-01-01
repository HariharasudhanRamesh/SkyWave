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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.MainActivity
import com.example.R
import com.example.data.remote.SupabaseReleaseInfo
import com.example.ui.theme.LocalSkyWaveGlass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

data class UpdateDownloadState(
    val isDownloading: Boolean = false,
    val progress: Float = 0f,
    val downloadedMb: Float = 0f,
    val totalMb: Float = 0f,
    val downloadedApk: File? = null,
    val needsInstallPerm: Boolean = false,
    val errorMsg: String? = null
)

object UpdateNotificationHelper {
    private const val CHANNEL_UPDATES_ID = "skywave_updates_channel"
    private const val UPDATE_NOTIFICATION_ID = 4299

    // Persistent process-wide scope so modal recompositions never cancel active APK downloads
    private val downloaderScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null
    private var activeCall: Call? = null

    @Volatile
    var dismissedVersionCode: Int = -1

    private val _downloadState = MutableStateFlow(UpdateDownloadState())
    val downloadState: StateFlow<UpdateDownloadState> = _downloadState.asStateFlow()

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

    fun startInAppDownload(context: Context, release: SupabaseReleaseInfo) {
        val appCtx = context.applicationContext
        if (_downloadState.value.isDownloading) return

        downloadJob?.cancel()
        _downloadState.value = UpdateDownloadState(
            isDownloading = true,
            progress = 0f,
            downloadedMb = 0f,
            totalMb = 0f,
            downloadedApk = null,
            needsInstallPerm = false,
            errorMsg = null
        )

        downloadJob = downloaderScope.launch {
            val result = downloadApkToCache(
                context = appCtx,
                url = release.downloadUrl,
                expectedVersionCode = release.versionCode,
                onCallCreated = { activeCall = it },
                onProgress = { frac, dl, tot ->
                    _downloadState.value = _downloadState.value.copy(
                        isDownloading = true,
                        progress = frac,
                        downloadedMb = dl,
                        totalMb = tot
                    )
                }
            )
            activeCall = null
            result.onSuccess { apkFile ->
                _downloadState.value = UpdateDownloadState(
                    isDownloading = false,
                    progress = 1f,
                    downloadedMb = apkFile.length() / (1024f * 1024f),
                    totalMb = apkFile.length() / (1024f * 1024f),
                    downloadedApk = apkFile,
                    errorMsg = null
                )
                withContext(Dispatchers.Main) {
                    launchApkInstaller(appCtx, apkFile)
                        .onSuccess { launched ->
                            _downloadState.value = _downloadState.value.copy(needsInstallPerm = !launched)
                            if (!launched) {
                                Toast.makeText(
                                    appCtx,
                                    "Allow Install unknown apps for SkyWave, then tap Install Now",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                        .onFailure { e ->
                            val msg = e.localizedMessage ?: "Could not launch installer"
                            _downloadState.value = _downloadState.value.copy(errorMsg = msg)
                            Toast.makeText(appCtx, msg, Toast.LENGTH_LONG).show()
                        }
                }
            }.onFailure { e ->
                val detail = "${e.javaClass.simpleName}: ${e.localizedMessage ?: "Download failed"}"
                _downloadState.value = UpdateDownloadState(
                    isDownloading = false,
                    progress = 0f,
                    downloadedMb = 0f,
                    totalMb = 0f,
                    downloadedApk = null,
                    errorMsg = detail
                )
                withContext(Dispatchers.Main) {
                    Toast.makeText(appCtx, "Update failed: $detail", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun cancelDownload(context: Context) {
        activeCall?.cancel()
        downloadJob?.cancel()
        activeCall = null
        downloadJob = null
        _downloadState.value = UpdateDownloadState()
        cleanupOldApks(context.applicationContext)
    }

    fun retryInstall(context: Context) {
        val ready = _downloadState.value.downloadedApk?.takeIf { it.exists() && it.length() > 500_000L } ?: return
        launchApkInstaller(context, ready)
            .onSuccess { launched ->
                _downloadState.value = _downloadState.value.copy(needsInstallPerm = !launched, errorMsg = null)
                if (!launched) {
                    Toast.makeText(
                        context,
                        "Allow Install unknown apps for SkyWave, then tap Install Now",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .onFailure { e ->
                _downloadState.value = _downloadState.value.copy(errorMsg = e.localizedMessage ?: "Install failed")
            }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Boolean> = runCatching {
        if (!apkFile.exists() || apkFile.length() < 500_000L) {
            error("Downloaded APK is incomplete (${apkFile.length()} bytes).")
        }
        // Guard against stale/cached APKs so the app never loops asking to update again
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(
                apkFile.absolutePath,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
        }
        if (pkgInfo != null) {
            val archiveCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode
            }
            if (archiveCode <= com.example.BuildConfig.VERSION_CODE) {
                apkFile.delete()
                error("Downloaded APK is build $archiveCode (same or older than installed ${com.example.BuildConfig.VERSION_CODE}). Please retry in a minute.")
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return@runCatching false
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
        expectedVersionCode: Int = 0,
        onCallCreated: (Call) -> Unit,
        onProgress: (fraction: Float, downloadedMb: Float, totalMb: Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        var apkFile: File? = null
        try {
            cleanupOldApks(context)
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val fileName = if (expectedVersionCode > 0) "SkyWave-v$expectedVersionCode.apk" else "SkyWave-update.apk"
            val target = File(updatesDir, fileName)
            apkFile = target

            val client = OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .followRedirects(false)
                .followSslRedirects(false)
                .build()

            var currentUrl = url.trim()
            if (currentUrl.isBlank()) error("Download URL is empty.")

            // Manually follow up to 10 HTTP 301/302/303/307/308 redirects (GitHub Releases uses 2x 302)
            var hops = 0
            var finalResp: okhttp3.Response? = null
            while (hops < 10) {
                val req = Request.Builder()
                    .url(currentUrl)
                    .header("User-Agent", "SkyWave-InApp-Updater/${com.example.BuildConfig.VERSION_NAME}")
                    .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                    .header("Cache-Control", "no-cache, no-store")
                    .header("Pragma", "no-cache")
                    .build()
                val call = client.newCall(req)
                onCallCreated(call)
                val resp = call.execute()
                if (resp.code in listOf(301, 302, 303, 307, 308)) {
                    val location = resp.header("Location")
                    resp.close()
                    if (location.isNullOrBlank()) {
                        error("Redirect HTTP ${resp.code} missing Location header")
                    }
                    currentUrl = location
                    hops++
                } else {
                    finalResp = resp
                    break
                }
            }

            val resp = finalResp ?: error("Too many redirects while downloading APK")
            resp.use {
                if (!it.isSuccessful) {
                    error("HTTP ${it.code} ${it.message}")
                }
                val body = it.body ?: error("Empty download response body")
                val totalBytes = body.contentLength()
                val totalMb = if (totalBytes > 0L) totalBytes / (1024f * 1024f) else 0f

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
                            if (now - lastReport > 100L || (totalBytes > 0L && copied == totalBytes)) {
                                lastReport = now
                                val dlMb = copied / (1024f * 1024f)
                                val frac = if (totalBytes > 0L) {
                                    (copied.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else -1f
                                onProgress(frac, dlMb, totalMb)
                            }
                        }
                    }
                }
                if (totalBytes > 0L && target.length() != totalBytes) {
                    val got = target.length()
                    target.delete()
                    error("Incomplete download ($got / $totalBytes bytes)")
                }
                if (target.length() < 500_000L) {
                    val got = target.length()
                    target.delete()
                    error("Downloaded file is too small ($got bytes)")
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
    onDismiss: () -> Unit,
    onSkipVersion: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val glass = LocalSkyWaveGlass.current
    val state by UpdateNotificationHelper.downloadState.collectAsState()
    var skipChecked by remember { mutableStateOf(false) }

    val displayVersion = release.versionName
        .removePrefix("SkyWave-")
        .let { if (it.startsWith("v", ignoreCase = true)) it else "v$it" }
    val dateLabel = release.publishedAt.take(10).ifBlank { "Latest" }

    Dialog(
        onDismissRequest = {
            if (!release.forceUpdate && !state.isDownloading) {
                if (skipChecked) onSkipVersion(release.versionCode)
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !release.forceUpdate && !state.isDownloading,
            dismissOnClickOutside = !release.forceUpdate && !state.isDownloading
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(if (glass.isDark) Color(0xF50B1624) else Color(0xF8F0F9FF))
                .border(1.dp, glass.accentBright.copy(alpha = 0.34f), RoundedCornerShape(30.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(glass.accent.copy(alpha = 0.18f))
                    .border(1.dp, glass.accentBright.copy(alpha = 0.42f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    tint = glass.accentBright,
                    modifier = Modifier.size(30.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Update available",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = displayVersion,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = glass.accentBright
                )
                Text(
                    text = "You have v${com.example.BuildConfig.VERSION_NAME} • $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (release.releaseNotes.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(glass.accent.copy(alpha = 0.08f))
                        .border(1.dp, glass.glassBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp)
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "[${displayVersion.removePrefix("v")}] - $dateLabel",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "🔥 Hot Features",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = glass.accentBright
                    )
                    Text(
                        text = UpdateNotificationHelper.formatCleanReleaseNotes(release.releaseNotes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (state.isDownloading) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (state.progress >= 0f) {
                        LinearProgressIndicator(
                            progress = { state.progress },
                            color = glass.accentBright,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        LinearProgressIndicator(
                            color = glass.accentBright,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                        )
                    }
                    val statusText = if (state.totalMb > 0f) {
                        String.format(
                            Locale.US,
                            "Downloading inside app… %.1f / %.1f MB (%d%%)",
                            state.downloadedMb,
                            state.totalMb,
                            (state.progress * 100).toInt().coerceIn(0, 100)
                        )
                    } else {
                        String.format(Locale.US, "Downloading inside app… %.1f MB", state.downloadedMb)
                    }
                    Text(
                        statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.accentBright,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (state.needsInstallPerm) {
                Text(
                    text = "Allow \"Install unknown apps\" for SkyWave in Settings, then return and tap Install now.",
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.accentBright,
                    textAlign = TextAlign.Center
                )
            }

            state.errorMsg?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }

            Text(
                text = "SkyWave.apk • Build ${release.versionCode}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = {
                    val readyFile = state.downloadedApk?.takeIf { it.exists() && it.length() > 500_000L }
                    if (readyFile != null) {
                        UpdateNotificationHelper.retryInstall(context)
                    } else {
                        UpdateNotificationHelper.startInAppDownload(context, release)
                    }
                },
                enabled = !state.isDownloading,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = glass.accentBright),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(
                    text = when {
                        state.isDownloading -> "Downloading…"
                        state.downloadedApk?.exists() == true -> "Install now"
                        state.errorMsg != null -> "Retry update"
                        else -> "Update now"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF031926)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.isDownloading) {
                    TextButton(onClick = { UpdateNotificationHelper.cancelDownload(context) }) {
                        Text("Cancel download", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    if (!release.forceUpdate) {
                        TextButton(
                            onClick = {
                                if (skipChecked) onSkipVersion(release.versionCode)
                                UpdateNotificationHelper.dismissedVersionCode = release.versionCode
                                UpdateNotificationHelper.cleanupOldApks(context)
                                onDismiss()
                            }
                        ) {
                            Text("Later", color = glass.accentBright, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    TextButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://github.com/HariharasudhanRamesh/SkyWave/releases/latest")
                                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                context.startActivity(intent)
                            }
                        }
                    ) {
                        Text("View on GitHub", color = glass.accentBright, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (!release.forceUpdate && !state.isDownloading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { skipChecked = !skipChecked }
                ) {
                    Checkbox(
                        checked = skipChecked,
                        onCheckedChange = { skipChecked = it },
                        colors = CheckboxDefaults.colors(checkedColor = glass.accentBright)
                    )
                    Text(
                        text = "Skip this version",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
