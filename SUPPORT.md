# Support & Troubleshooting Guide

Welcome to **SkyWave** support! This guide helps you install, update, troubleshoot, and get help with the **latest supported release (`v4.6.0` • 100 Upgrades, Login Fixes & Speed Engine, `versionCode 460`)**.

## Latest Supported Version

Only **SkyWave `v4.6.0` (`versionCode 460`)** is supported and available for download:

- **Direct Signed APK:** [Download SkyWave.apk (v4.6.0)](https://github.com/HariharasudhanRamesh/SkyWave/releases/download/v4.6.0/SkyWave.apk)
- **Latest Release Shortcut:** [releases/latest/download/SkyWave.apk](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest/download/SkyWave.apk)
- **Official Website:** [https://skywave-app.vercel.app](https://skywave-app.vercel.app)
- **Permanent Signing Cert (SHA-256):** `ba1b6f3554f7599e5acebf1d72f3449a9b77b426df792d6de6b94cab4a812b7e`

All older versions (`< 4.6.0`) have been retired and removed. Please always stay on the latest build for security, streaming fixes, and in-place updates.

## Where to Get Help

- **Bug Reports & Feature Requests:** [Open a GitHub Issue](https://github.com/HariharasudhanRamesh/SkyWave/issues) (include your Android version, phone model, and steps to reproduce — plus the `Log` output if playback fails).
- **Security Vulnerabilities:** Please report privately through [GitHub Security Advisories](https://github.com/HariharasudhanRamesh/SkyWave/security/advisories) (see [SECURITY.md](./SECURITY.md)).

## Common Troubleshooting

### 1. In-Place Update Says "App not installed"
- Versions **`v1.6.1` and newer** share the permanent `my-upload-key.jks` signature and update smoothly in-place while keeping your library, playlists, and login session.
- If you are upgrading from an older debug-signed build (`v1.0.0`–`v1.6.0`), uninstall it once and install **`v4.6.0`** cleanly.

### 2. Notifications Not Appearing (Downloads / New Releases / Updates)
- Open **Android Settings → Apps → SkyWave → Notifications** and make sure **Allow notifications** is enabled.
- Verify individual channels (**Downloads**, **New Releases**, **App Activity**, **Updates**) are turned on.
- On Vivo/iQOO OriginOS, Xiaomi, or Oppo devices, set **Battery** to **Unrestricted** so background playback, Origin Island, and notifications are never killed.

### 3. Voice Search or Song Identifier Not Detecting Audio
- Grant **Microphone (`RECORD_AUDIO`)** permission when prompted.
- Select your preferred language chip (`Auto`, Tamil, Hindi, Telugu, Malayalam, Kannada, etc.) inside the Voice Search or Identify Song dialog.
- For pure instrumental tracks without vocals, tap **Instrumental? Open Google Sound Search** inside the Identify Song modal.

### 4. WhatsApp Status / Story Card Sharing
- Make sure WhatsApp (or WhatsApp Business) is installed on your device.
- Tap **Status** or **Share Story Card (WhatsApp Status)** inside the track menu (`⋮`) or Wrapped deck and wait 1–2 seconds while the high-res 1080×1920 PNG card is rendered.

### 5. Online Audio or Video Buffering / Stream Issue
- Tap **Video Quality** (`Auto` / `360p` / `480p` / `720p HD` / `1080p Full HD`) in Video Mode to switch resolution instantly if your connection is slow.
- Tap the status pill to retry, or open **Log** to inspect/export stream diagnostics when reporting an issue.

### 6. Cloud Backup & Cross-Device Restore
- Sign in with your email/Gmail account on launch (or in **Settings → Backup & Storage**) to automatically back up your profile photo, playlists, liked songs, listening history, recent searches, and EQ preferences to Supabase.
- Open **Settings → Backup & Storage** anytime to view last sync status, or tap **Backup Now** / **Restore Now**.
- When reinstalling SkyWave or moving to a new phone, sign in with the exact same account and your backed-up data restores and smart-merges automatically.
