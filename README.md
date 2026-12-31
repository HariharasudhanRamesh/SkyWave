<div align="center">

<!-- Colourful Animated Gradient Hero Banner -->
<img src="./assets/skywave-banner.svg" width="100%" alt="SkyWave v1.3.0 — Vibrant Liquid Glass Music & Video Streaming" />

<br/>

<!-- App Icon + Colourful Shields -->
<img src="./assets/skywave-logo.png" width="96" height="96" alt="SkyWave App Logo" />

# **SkyWave 🌊✨**
### **The Next-Gen Colourful Liquid Glass Music & Video Player for Android**
*Fast YouTube Music & Synced Video · Direct 320k AAC · +9 dB Audio Amplifier · Vivo Origin / Notch Island · Supabase Auto-Updater*

<br/>

[![Latest Release](https://img.shields.io/github/v/release/HariharasudhanRamesh/SkyWave?style=for-the-badge&logo=github&color=38BDF8&labelColor=0F172A&label=RELEASE)](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest)
[![Direct APK](https://img.shields.io/badge/DOWNLOAD-SkyWave.apk-0EA5E9?style=for-the-badge&logo=android&logoColor=white&labelColor=0F172A)](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest/download/SkyWave.apk)
[![Live Website](https://img.shields.io/badge/WEBSITE-LIVE_ON_VERCEL-EC4899?style=for-the-badge&logo=vercel&logoColor=white&labelColor=0F172A)](https://skywave-app-hari-4687.vercel.app)
[![License](https://img.shields.io/badge/LICENSE-APACHE_2.0-8B5CF6?style=for-the-badge&labelColor=0F172A)](./LICENSE)
[![Supabase](https://img.shields.io/badge/CLOUD-SUPABASE_RLS-10B981?style=for-the-badge&logo=supabase&logoColor=white&labelColor=0F172A)](https://supabase.com)
[![Platform](https://img.shields.io/badge/ANDROID-7.0%2B_(API_24--37)-22D3EE?style=for-the-badge&logo=android&logoColor=white&labelColor=0F172A)](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest)

<br/>

[**⬇ Download SkyWave.apk (v1.7.1)**](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest/download/SkyWave.apk) &nbsp;•&nbsp;
[**🌐 Official Website**](https://skywave-app.vercel.app) &nbsp;•&nbsp;
[**📋 Releases & Changelog**](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest) &nbsp;•&nbsp;
[**🔒 Security Policy**](./SECURITY.md)

<br/>

<img src="./assets/skywave-divider.svg" width="100%" alt="gradient divider" />

## 🎨 **Vibrant Liquid Glass Showcase**

<img src="./assets/skywave-showcase.jpg" width="100%" alt="SkyWave 3-Phone Liquid Glass Showcase — 15-Band EQ, Player Capsule & Synced Lyrics" />

<br/>

| 🌊 Liquid Glass Hero Edition | 🎧 Dynamic Artwork Tinting |
| :---: | :---: |
| <img src="./assets/skywave-hero.jpg" width="440" alt="SkyWave Hero Theme" /> | <img src="./assets/skywave-artwork.jpg" width="440" alt="SkyWave Dynamic Artwork" /> |

</div>

<img src="./assets/skywave-divider.svg" width="100%" alt="gradient divider" />

## 🚀 **What's New in v1.3.0 — Stream Fix & Amplified Audio!**

> **Fixed `"Stream issue • Tap to retry"` permanently!** Upgraded the entire extraction & playback pipeline to match **LastWave-style** speed, reliability, and loud, crisp audio clarity.

| Fix / Upgrade | Colourful Breakdown |
|---|---|
| **⚡ Live-Verified Multi-Client Engine** | Switched to **`VISIONOS` (`0.1` / Client `101`)** + **`ANDROID_VR` (`1.62.27` / Client `28`)** with proper `X-YouTube-Client-Name` / `Version` headers, no-referer direct CDN streaming, and `302` redirect acceptance — verified `HTTP 200` / `206` live! |
| **🎶 Official JioSaavn Direct 320 kbps API** | Replaced dead community proxies (`saavn.dev`, `jio.shnwaz.dev`, `privatecvc2`) with **direct `jiosaavn.com/api.php` DES-ECB decryption** for instant, unblocked 320 kbps AAC songs worldwide! |
| **🔊 +9 dB Audio Amplifier (`LoudnessEnhancer`)** | Added hardware-accelerated **`LoudnessEnhancer`** with soft anti-clipping BassBoost headroom + a sleek **Audio Amplifier** slider inside the 15-Band Equalizer (persisted in DataStore). |
| **🐛 Pinpoint Diagnostics (`Log` Button)** | Every InnerTube client's HTTP code, `playabilityStatus`, format count (`a=/v=/m=`), CDN probe result, and Saavn decryption result now appears cleanly inside the **Stream Diagnostics Log**! |
| **🔄 Live Mirror Cleanup** | Removed dead Piped/Invidious mirrors causing 20s timeouts; promoted live `api.piped.private.coffee` for blazing-fast resolution. |

<img src="./assets/skywave-divider.svg" width="100%" alt="gradient divider" />

## ✨ **Complete Feature Matrix**

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🎬 Online Audio + Synced Video</h3>
      <p>Seamless <b>Song ↔ Video</b> toggle preserving exact playback position (<code>seekTo</code>). Uses <b><code>MergingMediaSource</code> (HLS + Progressive)</b> with a 6-hour in-memory TTL cache and auto HTTP 403 retry.</p>
    </td>
    <td width="50%" valign="top">
      <h3>🔊 Amplified Audio &amp; 15-Band Pro EQ</h3>
      <p>Hardware <b><code>LoudnessEnhancer</code> (+0 to +9 dB)</b>, 15-band parametric EQ, AutoEQ presets (Harman, XM5, AirPods Pro 2, HD600), Bass Boost, Spatial Virtualizer, gapless &amp; crossfade.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🏝️ Vivo Origin Island &amp; Notch Island</h3>
      <p>Safe Vivo/iQOO &amp; OriginOS detection with colorized (<code>#0EA5E9</code>) live capsule popup, animated waveform, expanded media card, and Android 15/16 Live Updates extras.</p>
    </td>
    <td width="50%" valign="top">
      <h3>🔋 Background &amp; Swipe-Away Survival</h3>
      <p>Foreground <b><code>MediaSessionService</code></b> with 256 MB LRU <b><code>SimpleCache</code></b>, <code>WAKE_MODE_NETWORK</code>, headset-disconnect pause, and uninterrupted playback after swiping from Recents.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🎤 Synced Karaoke Lyrics (LRCLIB)</h3>
      <p>Real-time LRC &amp; word-level sync with romanization, translation, wave/classic/halo animations, offset tuning, and offline <code>.lrc</code> caching.</p>
    </td>
    <td width="50%" valign="top">
      <h3>🔄 Supabase Auto-Updater &amp; Security</h3>
      <p>Checks <b>Supabase <code>app_releases</code></b> (HTTPS + RLS) on launch and alerts users with a <b>Liquid Glass Update Popup + Notification</b>. Cleartext HTTP blocked, backup exclusions active, 16 MB import cap.</p>
    </td>
  </tr>
</table>

<img src="./assets/skywave-divider.svg" width="100%" alt="gradient divider" />

## 📥 **Download & Installation**

<div align="center">

| Channel | Direct Link | Details |
|---|---|---|
| **🤖 Latest Android APK** | **[Download SkyWave.apk](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest/download/SkyWave.apk)** | `v1.3.0` (`versionCode 130`) • Android 7.0+ |
| **🌐 Official Web App** | **[skywave-app-hari-4687.vercel.app](https://skywave-app-hari-4687.vercel.app)** | Liquid Glass landing page & live capsule demo |
| **📄 GitHub Pages (SEO)** | **[hariharasudhanramesh.github.io/SkyWave](https://hariharasudhanramesh.github.io/SkyWave/)** | Indexed metadata & [`sitemap.xml`](https://hariharasudhanramesh.github.io/SkyWave/sitemap.xml) |
| **📦 GitHub Packages** | **[View Packages](https://github.com/HariharasudhanRamesh/SkyWave/packages)** | Automated GHCR release artifact |

</div>

1. Download **[SkyWave.apk](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest/download/SkyWave.apk)**.
2. Enable **Install from unknown sources** for your browser/file manager.
3. Open SkyWave → Allow **Notifications** & (on Vivo/iQOO) **Unrestricted Battery** for smooth Origin Island & background survival.

<img src="./assets/skywave-divider.svg" width="100%" alt="gradient divider" />

## 🏗️ **Streaming & Playback Architecture**

```mermaid
flowchart LR
    UI["🌈 Liquid Glass UI\n(Jetpack Compose)"] --> PC["PlayerController\n(Media3 ExoPlayer)"]
    PC --> SR["StreamResolver\n(6h Cache + 403 Retry)"]
    SR --> YT["VISIONOS / ANDROID_VR\n/ IOS InnerTube"]
    SR --> SV["JioSaavn Direct API\n(DES-ECB 320k AAC)"]
    SR --> PM["Piped Mirror\n(private.coffee)"]
    PC --> FX["AudioEffectsController\n(15-Band EQ + +9 dB Amp)"]
    PC --> SVC["SkyWavePlaybackService\n(SimpleCache + Origin Island)"]
    UI --> SUP["Supabase Cloud\n(Auto-Updater • RLS)"]
```

---

## 🛠️ **Build Locally**

```bash
git clone https://github.com/HariharasudhanRamesh/SkyWave.git
cd SkyWave
cp .env.example .env
./gradlew assembleDebug
```

---

## 📝 **Changelog Summary**

- **`v1.5.0`** — Eliminated 2s cold-start black screen (Android 12+ native `windowSplashScreenBackground` theme), added **2s Animated Liquid Glass Logo Splash Intro**, integrated **Supabase Email/Password Auth** (Login, Create Account, Guest mode, session persistence & Sign Out in Settings), and deferred startup update check for zero lag.
- **`v1.4.0`** — Fixed JioSaavn empty search bug (2-step `autocomplete.get` → `song.getDetails` → DES-ECB 320k AAC), added **In-App APK Updater Dialog** with progress bar & `FileProvider` install flow, dual-source update sync (Supabase + GitHub Releases API).
- **`v1.3.0`** — Fixed `"Stream issue • Tap to retry"` (live `VISIONOS`/`ANDROID_VR` headers, `302` redirect probe), added `+9 dB LoudnessEnhancer` amplifier, detailed diagnostics log & vibrant README.
- **`v1.2.0`** — Google Search Console SEO & `sitemap.xml`, `app_releases` schema alignment.
- **`v1.1.0`** — HLS `MergingMediaSource` synced audio/video fix, colorized OriginOS capsule extras, automated tag-release CI.
- **`v1.0.0`** — Initial public release with Supabase sync, security hardening, and Apache-2.0 license.

---

<div align="center">

## 💜 **Credits & Community**

Built with ❤️ by **[HariharasudhanRamesh](https://github.com/HariharasudhanRamesh)** · Powered by **Media3 ExoPlayer**, **Jetpack Compose**, **LRCLIB**, **Supabase**, & **Vercel**

[![GitHub Stars](https://img.shields.io/github/stars/HariharasudhanRamesh/SkyWave?style=social)](https://github.com/HariharasudhanRamesh/SkyWave)
&nbsp;
[![Report Issue](https://img.shields.io/badge/Issues-Bug_Report-F43F5E?style=flat-square&logo=github)](https://github.com/HariharasudhanRamesh/SkyWave/issues)
&nbsp;
[![Security](https://img.shields.io/badge/Security-Policy-38BDF8?style=flat-square&logo=shield)](./SECURITY.md)

**Licensed under the [Apache License 2.0](./LICENSE)**

</div>
