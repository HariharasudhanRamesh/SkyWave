# SkyWave 🌊

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-38BDF8.svg)](./LICENSE)
[![Platform: Android](https://img.shields.io/badge/Platform-Android_7.0%2B-3DDC84.svg)](https://github.com/HariharasudhanRamesh/SkyWave/releases)
[![Latest Release](https://img.shields.io/github/v/release/HariharasudhanRamesh/SkyWave?color=38BDF8&label=Release)](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest)
[![Supabase](https://img.shields.io/badge/Cloud-Supabase_HTTPS%2FRLS-3ECF8E.svg)](https://supabase.com)
[![Security Policy](https://img.shields.io/badge/Security-Policy-0EA5E9.svg)](./SECURITY.md)

**SkyWave** is a Sky Blue liquid-glass music and video streaming player for Android featuring synced lyrics, a 15-band equalizer, offline downloads, Vivo Origin Island live capsule support, YouTube Music InnerTube playback with multi-mirror fallback, and Supabase cloud sync.

---

## 📥 Download APK

Get the latest ready-to-install Android APK directly from GitHub Releases:

- **Direct Download (Latest):** [SkyWave.apk](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest/download/SkyWave.apk)
- **All Releases:** [GitHub Releases Page](https://github.com/HariharasudhanRamesh/SkyWave/releases)

> After downloading, enable *Install from unknown sources* for your browser or file manager to install the APK on Android 7.0+ (API 24+).

---

## ✨ Features

- **Liquid Glass UI** — Sky Blue glassmorphic Material 3 interface built with Jetpack Compose, dynamic artwork tinting, and customizable fonts & themes (Dark, OLED, Light, System).
- **Audio & Video Streaming** — YouTube Music InnerTube extraction with automatic fallback across Piped, Invidious, and Saavn 320 kbps streams using Media3 ExoPlayer.
- **Synced Lyrics** — Real-time LRC & word-level karaoke lyrics powered by [LRCLIB](https://lrclib.net) with romanization, translation, offset control, and offline `.lrc` caching.
- **Pro Audio Engine** — 15-band equalizer, bass boost, virtualizer, gapless playback, crossfade, silence skip, and DAC driver modes.
- **Offline Downloads & Backups** — Save tracks with lyrics locally, scan local folders with zero-permission SAF, and export/import cookie-free JSON/M3U8/CSV backups (16 MB safety cap).
- **Vivo Origin Island** — Live capsule notification with artwork, equalizer bars, and expanded media controls.
- **Supabase Cloud Ready** — Pre-configured HTTPS + RLS client (`SupabaseClient.kt`) connected to Supabase for release metadata, genres, authentication, and favorites sync.
- **Bilingual Support** — English and Tamil (`தமிழ்`) interface support.

---

## 🔒 Security Features

- Strict HTTPS-only networking (`network_security_config.xml` + `usesCleartextTraffic="false"`).
- Supabase Row-Level Security (RLS) with public publishable key only — no admin/service secrets in client code.
- Android Auto Backup & device-transfer exclusions for DataStore and SharedPreferences.
- 16 MB streaming read cap for backup/playlist imports.
- Automated CI build & verification workflow via GitHub Actions.

See [SECURITY.md](./SECURITY.md) for full details and vulnerability reporting.

---

## ☁️ Supabase Configuration

SkyWave connects to Supabase via `BuildConfig` fields configured in `app/build.gradle.kts` (and overridable via `.env`):

```env
SUPABASE_URL=https://ocksvrocgkmncsvfqgwg.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_vach6tYYjThyAfbvChskgg_wCF43hzR
```

1. Copy `.env.example` to `.env` if customizing your own Supabase project.
2. Ensure Row-Level Security (RLS) is enabled on all user tables in Supabase.
3. Never commit service-role keys, keystores, or `.env` files.

---

## 🛠️ Build Locally

**Prerequisites:** JDK 17+, Android Studio (with Android SDK API 37 / build-tools).

```bash
git clone https://github.com/HariharasudhanRamesh/SkyWave.git
cd SkyWave
cp .env.example .env
./gradlew assembleDebug
```

The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## 📄 License

Licensed under the [Apache License 2.0](./LICENSE). Copyright © 2026 HariharasudhanRamesh.
