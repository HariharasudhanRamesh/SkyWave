<div align="center">

<img src="./assets/skywave-logo.png" width="128" height="128" alt="SkyWave Logo" />

# SkyWave 🌊

### **Free, Open-Source Android YouTube Music & Video Streaming App**
*Built with Kotlin · Jetpack Compose · Media3 ExoPlayer · Sky Blue Liquid Glass UI*

<br/>

[![Latest Release](https://img.shields.io/github/v/release/HariharasudhanRamesh/SkyWave?color=38BDF8&label=Latest%20Release&style=for-the-badge)](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest)
[![Download APK](https://img.shields.io/badge/Download-SkyWave.apk-0EA5E9?logo=android&logoColor=white&style=for-the-badge)](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest/download/SkyWave.apk)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-38BDF8.svg?style=for-the-badge)](./LICENSE)
[![Supabase](https://img.shields.io/badge/Cloud-Supabase_HTTPS%2FRLS-3ECF8E.svg?logo=supabase&logoColor=white&style=for-the-badge)](https://supabase.com)

<br/>

<img src="./assets/skywave-hero.jpg" width="100%" alt="SkyWave Liquid Glass Hero Banner" />

</div>

---

## 📥 Download & Install

| Channel | Link | Notes |
|---|---|---|
| **Direct Latest APK** | **[SkyWave.apk](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest/download/SkyWave.apk)** | Recommended • Always points to latest release |
| **Latest Release Page** | **[GitHub Releases (Latest)](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest)** | Release notes, SHA-256 & previous versions |
| **Official Web Page** | **[hariharasudhanramesh.github.io/SkyWave](https://hariharasudhanramesh.github.io/SkyWave/)** | SEO landing page & [`sitemap.xml`](https://hariharasudhanramesh.github.io/SkyWave/sitemap.xml) |
| **GitHub Packages** | **[Packages Tab](https://github.com/HariharasudhanRamesh/SkyWave/packages)** | Automated GHCR release artifact workflow included |

> **Requirements:** Android 7.0+ (API 24+). Enable *Install from unknown sources* for your browser or file manager after downloading `SkyWave.apk`.

---

## 🎨 Visual Showcase

<div align="center">

| Hero Visual & Glass Theme | Artwork & Dynamic Tinting |
| :---: | :---: |
| <img src="./assets/skywave-hero.jpg" width="420" alt="SkyWave Hero Theme" /> | <img src="./assets/skywave-artwork.jpg" width="420" alt="SkyWave Dynamic Artwork" /> |

</div>

---

## ✨ Complete Feature Matrix

| Category | Features |
|---|---|
| **🎵 Online Audio + Synced Video** | `StreamResolver` with **6-hour in-memory TTL cache**, automatic **HTTP 403 re-fetch**, multi-mirror fallback (YouTube Music InnerTube, Piped, Invidious, Saavn 320 kbps), and **`MergingMediaSource` (HLS + Progressive)** for **zero silent-video bugs** while preserving exact `seekTo` position between Song ↔ Video. |
| **🔋 Background Playback & Survival** | Foreground `MediaSessionService` (`SkyWavePlaybackService`) with **256 MB LRU `SimpleCache`**, `WAKE_MODE_NETWORK`, headset/Bluetooth disconnect handling (`ACTION_AUDIO_BECOMING_NOISY`), and **`onTaskRemoved` swipe-away survival** while playing. |
| **🔔 Rich Media Notification** | High-res artwork, title, artist, scrubbing seekbar, **Previous / Play-Pause / Next / Favorite / Close** controls, and direct tap-to-open **Now Playing** deep-link (`EXTRA_OPEN_NOW_PLAYING`). |
| **🏝️ Vivo Origin Island & Notch Island** | Safe Vivo/iQOO & OriginOS detection (`VivoOriginHelper`), colorized (`#0EA5E9`) live capsule extras (`OriginIslandManager`), Android 15/16 `setRequestPromotedOngoing` support, and **Settings → Origin Island** DataStore toggle with interactive tap-to-expand preview. |
| **🔄 In-App Auto-Updater** | Automatically checks **Supabase `public.app_releases`** (`flavor = 'vivoOrigin'`, `is_latest = true`) over HTTPS + RLS on launch and alerts existing users with both a **Liquid Glass Update Popup** and an **Android System Notification**. |
| **🎤 Synced Lyrics (LRCLIB)** | Real-time LRC & word-level karaoke lyrics with romanization, translation, offset tuning, wave/classic/halo animations, and offline `.lrc` caching. |
| **🎚️ 15-Band Pro Equalizer** | Hardware audio effects, bass boost, virtualizer, gapless playback, crossfade, silence skip, playback speed/pitch, and DAC driver modes. |
| **💾 Offline Downloads & Local Music** | Save tracks + lyrics offline, zero-permission SAF local folder scanning (`MP3/FLAC/M4A`), and cookie-free **JSON / M3U8 / CSV** backup & restore (16 MB safety cap). |
| **🌍 Bilingual & Liquid Glass UI** | Dynamic artwork color tinting, Dark / OLED / Light / System themes, 20 bundled fonts, **English & Tamil (`தமிழ்`)** localization, and spring transitions. |

---

## 🏗️ Architecture Overview

```mermaid
flowchart LR
    UI["Jetpack Compose\nLiquid Glass UI"] --> VM["SkyWaveViewModel"]
    VM --> PC["PlayerController\n(ExoPlayer + MergingMediaSource)"]
    PC --> SR["StreamResolver\n(6h Cache + 403 Retry)"]
    SR --> YT["InnerTube / Piped /\nInvidious / Saavn"]
    PC --> SVC["SkyWavePlaybackService\n(MediaSessionService + SimpleCache)"]
    SVC --> OI["VivoOriginHelper &\nOriginIslandManager"]
    UI --> SUP["SupabaseClient\n(HTTPS + RLS Auto-Updater)"]
    SUP --> DB[("Supabase\npublic.app_releases")]
```

---

## 🔒 Security & Privacy

- **HTTPS-Only Networking** — `usesCleartextTraffic="false"` + explicit [`network_security_config.xml`](./app/src/main/res/xml/network_security_config.xml).
- **Supabase RLS** — Public publishable key only; zero service-role keys in the repo or APK.
- **Backup Exclusions** — DataStore & SharedPreferences excluded from Android Auto Backup / device transfers.
- **Safe Imports** — Strict 16 MB streaming read cap on JSON/M3U8/CSV imports.
- **Policy** — See [`SECURITY.md`](./SECURITY.md) to report vulnerabilities privately.

---

## 🛠️ Build Locally

**Prerequisites:** JDK 17+, Android Studio (Android SDK API 37).

```bash
git clone https://github.com/HariharasudhanRamesh/SkyWave.git
cd SkyWave
cp .env.example .env
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

---

## 📄 License

Licensed under the [Apache License 2.0](./LICENSE). Copyright © 2026 **HariharasudhanRamesh**.
