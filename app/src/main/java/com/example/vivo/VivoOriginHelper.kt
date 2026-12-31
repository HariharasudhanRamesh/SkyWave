package com.example.vivo

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R

data class DeviceOriginInfo(
    val isVivoOrIqoo: Boolean,
    val isOriginOs: Boolean,
    val osDisplayLabel: String,
    val manufacturerLabel: String,
    val capsuleSupported: Boolean
)

/**
 * Safely detects Vivo / iQOO devices, OriginOS versions, and permission states,
 * and attaches compatible Live Capsule / Android 15-16 Live Update extras
 * without crashing on any non-Vivo Android device.
 */
object VivoOriginHelper {

    fun isVivoOrIqoo(): Boolean {
        val m = Build.MANUFACTURER.orEmpty().lowercase()
        val b = Build.BRAND.orEmpty().lowercase()
        return m.contains("vivo") || m.contains("iqoo") || b.contains("vivo") || b.contains("iqoo")
    }

    fun getSystemProperty(key: String): String {
        return runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getMethod("get", String::class.java, String::class.java)
            (method.invoke(null, key, "") as? String).orEmpty().trim()
        }.getOrDefault("")
    }

    fun getOriginOsVersion(): String {
        val candidates = listOf(
            "ro.vivo.os.version",
            "ro.vivo.product.version",
            "ro.vivo.os.build.display.id",
            "ro.build.version.incremental"
        )
        for (key in candidates) {
            val v = getSystemProperty(key)
            if (v.isNotBlank()) return v
        }
        return ""
    }

    fun isOriginOs(): Boolean {
        if (!isVivoOrIqoo()) return false
        val name = getSystemProperty("ro.vivo.os.name").lowercase()
        val version = getOriginOsVersion().lowercase()
        return name.contains("origin") || version.contains("origin") || version.isNotBlank()
    }

    fun getDeviceOriginInfo(): DeviceOriginInfo {
        val vivo = isVivoOrIqoo()
        val origin = isOriginOs()
        val version = if (vivo) getOriginOsVersion() else ""
        val brand = Build.BRAND.orEmpty().replaceFirstChar { it.uppercase() }.ifBlank { "Android" }
        val osLabel = when {
            origin && version.isNotBlank() -> "OriginOS • $version"
            origin -> "OriginOS"
            vivo && version.isNotBlank() -> "Vivo / Funtouch • $version"
            vivo -> "Vivo / iQOO"
            else -> "Android ${Build.VERSION.RELEASE ?: ""}".trim()
        }
        return DeviceOriginInfo(
            isVivoOrIqoo = vivo,
            isOriginOs = origin,
            osDisplayLabel = osLabel,
            manufacturerLabel = "$brand ${Build.MODEL.orEmpty()}".trim(),
            capsuleSupported = origin || Build.VERSION.SDK_INT >= 35
        )
    }

    fun areNotificationsEnabled(context: Context): Boolean {
        val runtimeOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
        return runtimeOk && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun isBatteryOptimizationIgnored(context: Context): Boolean {
        return runCatching {
            val pm = context.getSystemService(PowerManager::class.java)
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        }.getOrDefault(false)
    }

    fun createBatteryOptimizationIntent(context: Context): Intent {
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        return if (direct.resolveActivity(context.packageManager) != null) {
            direct
        } else {
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        runCatching {
            context.startActivity(
                createBatteryOptimizationIntent(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            runCatching {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
        }
    }

    /**
     * Enriches a media notification builder with Vivo OriginOS Live Capsule metadata
     * and Android 15/16 Live Updates compatible extras safely.
     */
    fun applyOriginIslandExtras(
        builder: NotificationCompat.Builder,
        context: Context,
        title: String,
        artist: String,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        showWaveform: Boolean,
        enabled: Boolean
    ) {
        if (!enabled) return
        val progressPercent = if (durationMs > 0L) {
            ((positionMs.toFloat() / durationMs.toFloat()) * 100f).toInt().coerceIn(0, 100)
        } else 0

        val extras = Bundle().apply {
            putString("android.substName", context.getString(R.string.app_name))
            putInt("vivo.summaryIconRes", R.mipmap.ic_launcher_round)
            putBoolean("vivo.isLiveCapsule", true)
            putBoolean("vivo.media.capsule.enabled", true)
            putString("vivo.media.capsule.title", title)
            putString("vivo.media.capsule.subtitle", artist)
            putBoolean("vivo.media.capsule.playing", isPlaying)
            putBoolean("vivo.media.capsule.waveform", showWaveform && isPlaying)
            putInt("vivo.media.capsule.progress", progressPercent)
            putLong("vivo.media.capsule.positionMs", positionMs)
            putLong("vivo.media.capsule.durationMs", durationMs)
            putBoolean("android.requestPromotedOngoing", isPlaying)
            putInt("android.colorized", 0xFF0EA5E9.toInt())
        }
        builder.addExtras(extras)
        builder.setCategory(NotificationCompat.CATEGORY_TRANSPORT)
        builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        builder.setOngoing(isPlaying)
        builder.setColor(0xFF0EA5E9.toInt())

        // Android 16 (API 36+) promoted ongoing Live Update API via safe reflection
        if (Build.VERSION.SDK_INT >= 36) {
            runCatching {
                val method = builder.javaClass.getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                method.invoke(builder, isPlaying)
            }
        }
    }
}
