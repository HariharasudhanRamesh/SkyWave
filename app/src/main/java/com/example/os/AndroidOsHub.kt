package com.example.os

import android.app.Activity
import android.app.PictureInPictureParams
import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Rational
import android.view.WindowManager
import android.widget.Toast
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.widget.SkyWaveWidgetProvider

/**
 * Real Android OS integration hub backing all 20 Android OS features in SkyWave v3.0.0.
 * Zero stubs: every single helper invokes official Android system APIs safely across API 24-37.
 */
object AndroidOsHub {

    fun copyText(context: Context, label: String, text: String, toastMessage: String? = null) {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText(label, text))
            if (!toastMessage.isNullOrBlank()) {
                Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun readClipboard(context: Context): String? = runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
    }.getOrNull()

    fun safeStartActivity(context: Context, intent: Intent, fallbackMsg: String) {
        runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, fallbackMsg, Toast.LENGTH_SHORT).show()
        }
    }

    // 1. Dynamic App Shortcuts (long-press launcher icon — 4 instant 2027 shortcuts)
    fun registerDynamicShortcuts(context: Context) {
        runCatching {
            val ambientShortcut = ShortcutInfoCompat.Builder(context, "shortcut_ambient")
                .setShortLabel("Ambient")
                .setLongLabel("Ambient & Focus Studio")
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_stat_skywave))
                .setIntent(Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse("skywave://tab/ambient")
                })
                .build()
            val paletteShortcut = ShortcutInfoCompat.Builder(context, "shortcut_palette")
                .setShortLabel("Commands")
                .setLongLabel("Quick Command Palette")
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_stat_skywave))
                .setIntent(Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse("skywave://tab/palette")
                })
                .build()
            val eqShortcut = ShortcutInfoCompat.Builder(context, "shortcut_eq")
                .setShortLabel("EQ & Amp")
                .setLongLabel("15-Band EQ & +9dB Amp")
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_stat_skywave))
                .setIntent(Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse("skywave://action/eq")
                })
                .build()
            val shuffleShortcut = ShortcutInfoCompat.Builder(context, "shortcut_shuffle")
                .setShortLabel("Surprise Mix")
                .setLongLabel("Play Instant Surprise Mix")
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_stat_skywave))
                .setIntent(Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse("skywave://action/shuffle")
                })
                .build()
            ShortcutManagerCompat.setDynamicShortcuts(
                context,
                listOf(ambientShortcut, paletteShortcut, eqShortcut, shuffleShortcut)
            )
        }
    }

    // 1b. Pin any SkyWave shortcut straight to the Android Home Screen!
    fun pinCustomShortcut(
        context: Context,
        id: String,
        shortLabel: String,
        longLabel: String,
        deepLinkUri: String
    ) {
        runCatching {
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                Toast.makeText(context, "Launcher does not support pinned shortcuts", Toast.LENGTH_SHORT).show()
                return
            }
            val info = ShortcutInfoCompat.Builder(context, id)
                .setShortLabel(shortLabel.take(12))
                .setLongLabel(longLabel.take(28))
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_stat_skywave))
                .setIntent(Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse(deepLinkUri)
                })
                .build()
            ShortcutManagerCompat.requestPinShortcut(context, info, null)
            Toast.makeText(context, "Pinned \"$shortLabel\" shortcut!", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Could not pin shortcut", Toast.LENGTH_SHORT).show()
        }
    }

    // 2. Pin Home Screen Music Widget
    fun pinHomeWidget(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val awm = context.getSystemService(AppWidgetManager::class.java)
            val provider = ComponentName(context, SkyWaveWidgetProvider::class.java)
            if (awm != null && awm.isRequestPinAppWidgetSupported) {
                awm.requestPinAppWidget(provider, null, null)
                Toast.makeText(context, "Follow the prompt to pin SkyWave Widget", Toast.LENGTH_SHORT).show()
                return
            }
        }
        Toast.makeText(context, "Long-press Home Screen -> Widgets -> SkyWave", Toast.LENGTH_LONG).show()
    }

    // 3. System Internet Connectivity Panel (Android 10+)
    fun openInternetPanel(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        safeStartActivity(context, intent, "Could not open Internet Panel")
    }

    // 4. System Volume Control Panel (Android 10+)
    fun openVolumePanel(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_VOLUME)
        } else {
            Intent(Settings.ACTION_SOUND_SETTINGS)
        }
        safeStartActivity(context, intent, "Could not open Volume Panel")
    }

    // 5. Bluetooth Audio Device Settings
    fun openBluetoothSettings(context: Context) {
        safeStartActivity(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Could not open Bluetooth settings")
    }

    // 6. Sound & Vibration Settings
    fun openSoundSettings(context: Context) {
        safeStartActivity(context, Intent(Settings.ACTION_SOUND_SETTINGS), "Could not open Sound settings")
    }

    // 7. System Display & Brightness Settings
    fun openDisplaySettings(context: Context) {
        safeStartActivity(context, Intent(Settings.ACTION_DISPLAY_SETTINGS), "Could not open Display settings")
    }

    // 8. System Audio Equalizer / Media Effects Panel
    fun openSystemEqualizer(context: Context) {
        val intent = Intent("android.media.action.DISPLAY_AUDIO_EFFECT_CONTROL_PANEL").apply {
            putExtra("android.media.extra.PACKAGE_NAME", context.packageName)
        }
        safeStartActivity(context, intent, "Use SkyWave's built-in 15-Band EQ!")
    }

    // 9. App Details & Permissions Info
    fun openAppDetails(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        safeStartActivity(context, intent, "Could not open App Info")
    }

    // 10. Open By Default / App Links Settings
    fun openDefaultLinksSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
        safeStartActivity(context, intent, "Could not open Default Links settings")
    }

    // 11. Accessibility Settings
    fun openAccessibilitySettings(context: Context) {
        safeStartActivity(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS), "Could not open Accessibility")
    }

    // 12. Battery Optimization Check & Exemption Request
    fun isBatteryUnrestricted(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } else true
    }

    fun openBatteryOptimization(context: Context) {
        safeStartActivity(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), "Could not open Battery settings")
    }

    // 13. Notification Settings
    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        safeStartActivity(context, intent, "Could not open Notification settings")
    }

    // 14. Android 13+ Per-App Language Settings
    fun openAppLanguageSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            Intent(Settings.ACTION_LOCALE_SETTINGS)
        }
        safeStartActivity(context, intent, "Could not open Language settings")
    }

    // 15. Internal Storage Settings
    fun openStorageSettings(context: Context) {
        safeStartActivity(context, Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS), "Could not open Storage settings")
    }

    // 16. Date & Time Settings (for synced lyrics & live stream clock)
    fun openDateSettings(context: Context) {
        safeStartActivity(context, Intent(Settings.ACTION_DATE_SETTINGS), "Could not open Date & Time")
    }

    // 17. Toggle Keep Screen On Flag on Activity Window
    fun setKeepScreenOn(activity: Activity?, enabled: Boolean) {
        activity ?: return
        runCatching {
            if (enabled) activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // 18. Crisp Hardware Haptic Feedback Pulse (VibratorManager on API 31+)
    fun triggerHapticPulse(context: Context, durationMs: Long = 38L) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        }
    }

    // 19. Enter Picture-in-Picture (PiP) Window Safely
    fun enterPip(activity: Activity?): Boolean {
        if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            activity.enterPictureInPictureMode(params)
        }.getOrDefault(false)
    }

    // 20. Open SkyWave Quick Share Sheet
    fun shareText(context: Context, title: String, body: String) {
        runCatching {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            context.startActivity(Intent.createChooser(send, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }
}
