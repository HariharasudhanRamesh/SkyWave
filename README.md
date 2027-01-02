<div align="center">

<!-- Colourful Animated Gradient Hero Banner -->
<img src="./assets/skywave-banner.svg" width="100%" alt="SkyWave 2027 (v4.6.0) — 100 New Upgrades, Login Fixes, Speed Engine &amp; Global 403 Stream Fix" />

<br/>

<!-- App Icon + Colourful Shields -->
<img src="./assets/skywave-logo.png" width="96" height="96" alt="SkyWave App Logo" />

# **SkyWave 🌊✨**
### **The Next-Gen Colourful Liquid Glass Music & Video Player for Android**
*10 Android Home Screen Widgets · 20 Offline Soundscapes · 20 HD Video Loops · AudD AI · TrackMatchValidator · Neon Glow 2027*

<br/>

[![Latest Release](https://img.shields.io/github/v/release/HariharasudhanRamesh/SkyWave?style=for-the-badge&logo=github&color=38BDF8&labelColor=0F172A&label=RELEASE)](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest)
[![Direct APK](https://img.shields.io/badge/DOWNLOAD-SkyWave.apk-0EA5E9?style=for-the-badge&logo=android&logoColor=white&labelColor=0F172A)](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest/download/SkyWave.apk)
[![Live Website](https://img.shields.io/badge/WEBSITE-LIVE_ON_VERCEL-EC4899?style=for-the-badge&logo=vercel&logoColor=white&labelColor=0F172A)](https://skywave-app.vercel.app)
[![License](https://img.shields.io/badge/LICENSE-APACHE_2.0-8B5CF6?style=for-the-badge&labelColor=0F172A)](./LICENSE)
[![Supabase](https://img.shields.io/badge/CLOUD-SUPABASE_RLS-10B981?style=for-the-badge&logo=supabase&logoColor=white&labelColor=0F172A)](https://supabase.com)
[![Platform](https://img.shields.io/badge/ANDROID-7.0%2B_(API_24--37)-22D3EE?style=for-the-badge&logo=android&logoColor=white&labelColor=0F172A)](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest)

<br/>

[**⬇ Download SkyWave.apk (v4.6.0 • 100 Upgrades + Login Fix)**](https://github.com/HariharasudhanRamesh/SkyWave/releases/download/v4.6.0/SkyWave.apk) &nbsp;•&nbsp;
[**🌐 Official Website**](https://skywave-app.vercel.app) &nbsp;•&nbsp;
[**📋 Releases & Changelog**](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest) &nbsp;•&nbsp;
[**🔒 Security Policy**](./SECURITY.md) &nbsp;•&nbsp;
[**🆘 Support**](./SUPPORT.md) &nbsp;•&nbsp;
[**📦 Release Rules**](./RELEASE_RULES.md)

<br/>

<img src="./assets/skywave-divider.svg" width="100%" alt="gradient divider" />

## 🎨 **v4.6.0 Speed, Login Fixes & 100 Upgrades Showcase**

<img src="./assets/skywave-v460-hero.jpg" width="100%" alt="SkyWave v4.6.0 — 100 New Upgrades, Login Fixes, Speed Engine &amp; Global 403 Stream Fix" />

<br/>

| 🔐 Auth Bugs Fixed &amp; Hardened | 🚀 100 New Upgrades (`u001`–`u100`) |
| :---: | :---: |
| <img src="./assets/skywave-v460-auth.jpg" width="440" alt="SkyWave v4.6.0 — Forgot Password, Resend Verify, No Login Flash &amp; Keystore Cache" /> | <img src="./assets/skywave-v460-upgrades.jpg" width="440" alt="SkyWave v4.6.0 — 100 New Upgrades Matrix (810 Total Live Features)" /> |
| 🌐 **App, Website, SEO &amp; Security** | ⚡ **Stream Engine (`ANDROID` / `IOS`)** |
| <img src="./assets/skywave-v460-ecosystem.jpg" width="440" alt="SkyWave v4.6.0 — GitHub, Vercel /watch SEO, /license &amp; Supabase RLS" /> | <img src="./assets/skywave-v454-streamfix.jpg" width="440" alt="SkyWave — ANDROID 20.10, IOS 20.51, Mid-Range Probe &amp; JioSaavn 320k" /> |

<br/>

### **🎬 Watch the Official `v4.6.0` AI-Narrated Demo Video (`89.5s` HD)**
[![Watch SkyWave v4.6.0 AI Demo Video](./assets/skywave-v460-hero.jpg)](https://skywave-app.vercel.app/watch)

[**▶ Open Watch Page (HD + AI Voice-Over)**](https://skywave-app.vercel.app/watch) &nbsp;•&nbsp; [**⬇ Direct MP4 Download (GitHub Pages)**](https://hariharasudhanramesh.github.io/SkyWave/videos/skywave-demo.mp4) &nbsp;•&nbsp; [**📦 Latest Release**](https://github.com/HariharasudhanRamesh/SkyWave/releases/latest)

</div>

<img src="./assets/skywave-divider.svg" width="100%" alt="gradient divider" />

## 🚀 **What's New in SkyWave `v4.6.0` — 100 Upgrades, Login Bug Fixes & Silky Speed!**

| Fix / Upgrade | Details |
|---|---|
| **🔐 Login & Auth Bugs Fixed (`AuthScreen`, `SupabaseClient`, `MainActivity`)** | Added **Forgot Password** (`resetPasswordForEmail`) & **Resend Confirmation Email** (`resendConfirmationEmail`), friendly error mapping (`invalid_credentials`, `email_not_confirmed`, `429`), transient retry on all auth calls, `AuthState.isLoaded` gate (**eliminates login screen flash on cold start!**), encoded fragment parsing (`skywave://auth-callback`), strict real UUID check (no fake `"verified_user"` fallback!), **`ImeAction.Next` / `Done`**, `autoCorrectEnabled = false`, and double-tap lock! |
| **⚡ Speed & Zero-Jank Smoothness (`SecureTokenStorage`, `AuthScreen`)** | Replaced perpetual 120 FPS aurora redraws behind the keyboard with static GPU radial orbs (cooler battery & instant typing!), added thread-safe in-memory Keystore decrypt cache (zero repeated IPC on DataStore emits), and guarded corrupt tokens after OS restore! |
| **🚀 100 NEW Working Upgrades (`SkyWaveV460Upgrades.kt`, `u001`–`u100`)** | Added **5 new categories (20 upgrades each = 100 total)** wired live inside Glass Lab (**`810` total live features!**): Auth & Security, Speed Engine, Stream Shield, Audio DSP Lab & Smart UX — lazy-allocated (`0 ms` cold-start cost)! |
| **✨ All `v4.5.5` & `v4.5.4` Fixes Preserved** | `BestPartAnalyzer` short-track crash fix, `ANDROID 20.10.38` / `IOS 20.51.39` rotation + 512 B mid-file 403 probe, leak-free `HeaderRegistry`, JioSaavn `320k→96k`, exact `Log` diagnostics, Voice AI, dedicated `/watch` Video SEO page, and `2027-01-02` Apache-2.0 copyright & `/license` page! |

<img src="./assets/skywave-divider.svg" width="100%" alt="gradient divider" />

## ✨ **Complete Feature Matrix**

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🎬 Online Audio + Synced Video</h3>
      <p>Seamless <b>Song ↔ Video</b> toggle preserving exact playback position (<code>seekTo</code>). Powered by <b>ANDROID (20.10.38) / IOS (20.10.4 &amp; 20.51.39) / ANDROID_VR</b> InnerTube, <b>mid-file HTTP 403 probe</b>, leak-free <b><code>HeaderRegistry</code></b>, <b>JioSaavn Direct 320k→96k</b>, and cross-host auto-retry.</p>
    </td>
    <td width="50%" valign="top">
      <h3>🔊 Amplified Audio &amp; 15-Band Pro EQ</h3>
      <p>Hardware <b><code>LoudnessEnhancer</code> (+0 to +9 dB)</b> with anti-clipping headroom, 15-band parametric EQ, AutoEQ presets, Bass Boost, Spatial Virtualizer, gapless &amp; crossfade.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🌏 13 Indian Languages + Live Backgrounds</h3>
      <p>Instant switching across English, Tamil, Hindi, Telugu, Malayalam, Kannada, Bengali, Marathi, Gujarati, Punjabi, Odia, Assamese &amp; Urdu — paired with <b>40 Live Animated Backgrounds</b>.</p>
    </td>
    <td width="50%" valign="top">
      <h3>🧭 Swipeable Tabs &amp; Scroll Collapse</h3>
      <p>Horizontal swipe between main tabs via <b><code>HorizontalPager</code></b>. Scrolling down smoothly collapses the bottom navigation bar and docks the Mini-Player at the bottom.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🏝️ Vivo Origin Island &amp; Notch Island</h3>
      <p>Safe Vivo/iQOO &amp; OriginOS detection with colorized (<code>#0EA5E9</code>) live capsule popup, animated waveform, expanded media card, and Android 15/16 Live Updates extras.</p>
    </td>
    <td width="50%" valign="top">
      <h3>🔐 Supabase Auth &amp; In-App Auto-Updater</h3>
      <p><b>Email/Password Login &amp; Sign Up</b> with <code>skywave://auth-callback</code> deep link, DataStore session persistence, plus <b>100% in-app APK downloading &amp; <code>FileProvider</code> install</b> with permanent keystore verification.</p>
    </td>
  </tr>
</table>

<img src="./assets/skywave-divider.svg" width="100%" alt="gradient divider" />

## 📥 **Download & Installation**

<div align="center">

| Channel | Direct Link | Details |
|---|---|---|
| **🤖 Latest Signed Release APK** | **[Download SkyWave.apk](https://github.com/HariharasudhanRamesh/SkyWave/releases/download/v4.6.0/SkyWave.apk)** | `v4.6.0` (`versionCode 460`) • `68.4 MB` • In-Place Update |
| **🌐 Official Web App** | **[skywave-app.vercel.app](https://skywave-app.vercel.app)** | Liquid Glass landing page & live Supabase sync |
| **📄 GitHub Pages (SEO)** | **[hariharasudhanramesh.github.io/SkyWave](https://hariharasudhanramesh.github.io/SkyWave/)** | Indexed metadata & [`sitemap.xml`](https://hariharasudhanramesh.github.io/SkyWave/sitemap.xml) |
| **📦 GitHub Packages** | **[View Packages](https://github.com/HariharasudhanRamesh/SkyWave/packages)** | Automated GHCR release artifact |

</div>

> **Permanent In-Place Updates:** Signed with `my-upload-key.jks` (`SHA-256: ba1b6f3554f7599e5acebf1d72f3449a9b77b426df792d6de6b94cab4a812b7e`). Devices on `v1.6.1+` update directly in-place without uninstalling or losing data. Older debug-signed builds (`v1.0.0`–`v1.6.0`) must be uninstalled once before installing `v4.6.0`.

<img src="./assets/skywave-divider.svg" width="100%" alt="gradient divider" />

## 🛡️ **Supported Versions**

Only the **latest release (`4.6.0` • 100 Upgrades + Login Fixes + Speed Engine)** is supported and available for download. All previous versions have been removed so users always stay on the safest, most up-to-date build.

| Version | Supported | Notes |
| --- | --- | --- |
| `4.6.0` (2027 Latest) | :white_check_mark: | Only supported & downloadable release |
| `< 4.6.0` (All older versions) | :x: | Retired & removed • Upgrade to `4.6.0` |

See **[SECURITY.md](./SECURITY.md)** for full security architecture and private vulnerability reporting, and **[SUPPORT.md](./SUPPORT.md)** for troubleshooting and help.

<img src="./assets/skywave-divider.svg" width="100%" alt="gradient divider" />

## 🏗️ **Streaming & Playback Architecture**

```mermaid
flowchart LR
    UI["🌈 Liquid Glass UI\n(Jetpack Compose)"] --> PC["PlayerController\n(Media3 ExoPlayer)"]
    PC --> SR["StreamResolver\n(25m TTL + Mid-Range Probe\n+ HeaderRegistry)"]
    SR --> YT["ANDROID 20.10 / IOS\n/ ANDROID_VR InnerTube"]
    SR --> SV["JioSaavn Direct API\n(2-Step DES-ECB 320k)"]
    SR --> PM["Piped Mirror\n(private.coffee)"]
    PC --> FX["AudioEffectsController\n(15-Band EQ + +9 dB Amp)"]
    PC --> SVC["SkyWavePlaybackService\n(SimpleCache + Origin Island)"]
    UI --> SUP["Supabase Cloud\n(Auth + Auto-Updater • RLS)"]
```

---

## 🛠️ **Build Locally**

```bash
git clone https://github.com/HariharasudhanRamesh/SkyWave.git
cd SkyWave
cp .env.example .env
./gradlew assembleRelease
```

See **[RELEASE_RULES.md](./RELEASE_RULES.md)** for signing, `apksigner` SHA-256 verification, and release automation.

---

## 📝 **Changelog Summary**

- **`v4.6.0` (100 Upgrades, Login Fixes & Speed Engine — Latest)** — Fixed login & deep-link bugs (`resetPasswordForEmail`, `resendConfirmationEmail`, friendly GoTrue errors, `AuthState.isLoaded` eliminating cold-start login flash, encoded fragment parsing, strict real UUID check, `ImeAction.Next`/`Done`, `autoCorrectEnabled = false`, double-tap lock), added in-memory Keystore decrypt cache & static GPU auth orbs, added **100 real upgrades (`SkyWaveV460Upgrades.kt`, `810` total live features)**, `2027-01-02` Copyright/Apache-2.0 Notice across App & Website, dedicated `/watch` SEO page, and fresh `v4.6.0` showcase images + `89.5s` AI demo video!
- **`v4.5.5` (BestPartAnalyzer Crash Fix)** — Fixed `IllegalArgumentException` empty-range crash (`max 10000 < min 12000`) when tapping `Best part` on tracks shorter than `33.3s` (`BestPartAnalyzer.kt`), audited all `coerceIn()` calls across the codebase, and added a duration-edge-case regression test in `SkyWaveCoreTest`.
- **`v4.5.4` (Global 403 Stream Fix & Diagnostics)** — Added `ANDROID (20.10.38)` & `IOS (20.51.39)` to InnerTube rotation (synced to Supabase `app_config`), upgraded `probeStreamUrl()` to a **512 B mid-file Range probe** catching fake-206 403 walls, added leak-free `HeaderRegistry` keyed by URL / `(id, itag)`, preserved `AAC + OPUS` fallbacks, probed JioSaavn Direct URLs (`320k → 160k → 96k`), added cross-host 403 rotation before re-fetching, and upgraded `Log` diagnostics with exact HTTP status code, host, MIME type & full chained root cause! Fresh **`v4.5.4`** showcase images + AI-narrated demo video!
- **`v4.5.3` (Voice AI & Self-Healing)** — Added Voice AI + Auto-Language Detection, live Self-Healing Auto-Fix, Resume Last Track on Reopen (`LastPlaybackStore`), `SimpleCache` bypass on `googlevideo.com`, and `450ms` instant playback start!
- **`v4.2.1` (Swipe-Stop Fix & Speed Upgrade)** — Fixed swipe-away from Recent Apps (`android:stopWithTask="true"` + unconditional `onTaskRemoved()` teardown stopping ExoPlayer, Ambient Studio & canceling notification cleanly while preserving Home/Lock Screen background play), halved root Compose recompositions (`400ms` change-only progress ticker), lowered `HorizontalPager` offscreen pages (`2` → `1`), and moved deduplicated widget broadcasts to `Dispatchers.IO`.
- **`v4.2.0` (Crystal Liquid Glass)** — **10 real Android Home Screen widgets** (`Widgets Studio (10)` with 1-tap pin), **2nd Quick Settings Tile (`SkyWave Ambient`)**, **Per-User Personalization Engine** (`PersonalizationEngine.kt`: custom greeting, vibe, *Picked For You* chips, Top Artist share %, language affinity & live widget snapshot), **balanced Small / Medium / Large hierarchy** (`Type.kt`, `20–24.dp` medium icons, refined Recent Searches), all-new **`v4.2.0` image set + AI demo video**, and upgraded Crystal Liquid Glass website!
- **`v4.1.0` (2027 Studio Ultimate)** — **14 bundled 48 kHz stereo offline Ambient & Focus soundscapes** (`AmbientSoundscapeEngine.kt`, 3-layer live mixer, 5 presets, sleep timer), **12 silky HD looping MP4 live video wallpapers** (`ExoPlayer` `TextureView`, auto-paused), **Raycast-style Quick Command Palette**, **4 static + 4 dynamic shortcuts** + Home Screen pin creator, upgraded Settings Live Status Hero & widget, plus deep playback/network/service bug fixes (`stopOnTaskClear`, per-URL headers, fresh `visitorData`, `Cache-Control: no-cache` probes, `NewPipeBridge` duplicate `User-Agent` fix, mid-video `BufferPreset` restore).
- **`v4.0.0` (2027 Edition)** — **Pure Liquid Glass 2027** (triple-orb aurora backdrop, `34.dp` pebble curves, dissolving rims), **500 NEW working 2027 features** (`SkyWave2027Catalog.kt`: Live Radio, Artist Mix, Mood Spaces, Tempo, Pitch, Timers, Sync Lab, Lyrics Pro, Glass UI Optics & Low-Data Tools — **`710` total live features!**), **HTTP/2 + 20 MB persistent HTTP disk cache**, **`Coil` `28%` RAM + `90ms` instant art fade**, AutoMirrored icon fixes, and full **`FEATURES DECLARATION`** update push!
- **`v3.1.0`** — Permanently fixed **Music → Video switching revert bug**; added full **Save / Merge / Sync YouTube Playlists to Library** (`SaveYouTubePlaylistDialog`, continuation pagination, `MIGRATION_3_4`, duplicate skipping, Android `ACTION_SEND` share-to-import).
- **`v3.0.0`** — Major milestone: **210 live features in Glass Lab** (**100 NEW `f91`–`f190` + 100 Upgraded + 20 real Android OS `a01`–`a20`**), live Search Bar + `NEW`/`OS`/`UP` badges, **`SkyWaveQuickTileService`** QS Tile, static & dynamic App Shortcuts, **`NetworkConnectivityMonitor`**, **`Coil ImageLoaderFactory`**, tuned OkHttp `ConnectionPool`, and upgraded Vercel website with AI showcase images + 60 FPS Canvas Feature Reel!
- **`v2.5.0`** — Fixed **offline download `HTTP 403`** with **1 MB chunked HTTP `Range` downloading** + full headers + **4-layer fallback** (NewPipe + JioSaavn 320k AAC); hardened playback auto-recovery on IO/HTTP errors; redesigned **2026 Fluid Non-Boxy Liquid Glass**; added 50 Glass Lab features (`90` total).
- **`v2.4.0`** — Fixed `"No results found"` globally across every tab & language via a **6-layer multi-source search pipeline** (YTM `WEB_REMIX` w/ `X-YouTube-Client-Name: 67` + `visitorData` + `API key` + `musicCardShelfRenderer`, Smart Query Normalization, Standard YouTube InnerTube `WEB`, `NewPipeExtractor v0.27.3` Search, live-verified `Piped` & `JioSaavn Direct` Multi-Type), added **`All`** & **`Live`** tabs (9 tabs total!), real-time **`Live & Broadcasts`** section on Home Feed with red `● LIVE` badge, **HLS live-edge playback**, **Liquid Glass Skeleton Shimmer loaders**, and full Artist/Album/Playlist fallback loading!
- **`v2.3.0`** — Converted **every popup** (`Volume`, `Video Quality`, `Voice Search`, `Identify Song`, `Offline Copy`, `Import URL`, `Lyric Card`, `Crash Log`) to Pure Liquid Glass (`LiquidGlassDialog`) with spring pop-in animation, replaced Google's dark Voice Search popup with an in-app Sky Blue pulsing `SpeechRecognizer` dialog, fixed Video PiP to true **YouTube-Premium edge-to-edge full-width video-only mode**, redesigned `CollectionDetailScreen` (full-bleed hero artwork, Search/Share/Locate/Sort pill & circular Sky Blue `⋮` rows), added **Glass Lab • 40 Features**, **User Feedback** (Supabase `public.user_feedback` + Email), **Share everywhere**, and a custom **animated spring Pull-to-Refresh** indicator!
- **`v2.2.0`** — Complete 7-tab Search & Discovery (`Tracks`, `Videos`, `Local`, `Podcasts`, `Artists`, `Albums`, `Playlists`) with `TOP ...` hero cards, Room-persisted Recent Searches (`X` & `Clear all`), dynamic Explore Genres & Moods (`FEmusic_moods_and_genres`), `FEmusic_charts` live charts on Home, InnerTube continuation infinite scroll, per-`(query, tab)` instant cache, `NewPipeExtractor v0.27.3` + `Media3 1.11.2` + core desugaring + Rhino/Media3 ProGuard rules, non-destructive Room `MIGRATION_2_3`, and Supabase remote `app_config` (`InnerTubeConfig`).
- **`v2.1.0`** — Added Now Playing media volume pill (`AudioManager.STREAM_MUSIC` slider + mute/unmute), Video Mode quality picker (`Auto` / `360p` / `480p` / `720p HD` / `1080p Full HD` preserving playback position), multi-language Voice Search (12 languages) & Song Identifier (`GraphicEq` sonar modal + Google Sound Search fallback), fixed WhatsApp Status / Story Card sharing (persistent coroutine scope + Android 11+ `<queries>`), added full App Notification Hub (downloads, new YouTube releases, playlist imports, backups & updates), and filtered Android `.trashed-` local files.
- **`v2.0.0`** — Added `♪ Best part` smart lyric chorus/hook analyzer in Now Playing, upgraded Wrapped to a 7-slide animated `Your Year in Sound` Story deck with per-user rolling stats + Mute/Unmute + `Share Card + Song` (audio file & playable link) + WhatsApp Status PNG, fixed the `All` chip bug with instant cached mood switching & two-phase feed loading, added Quick Dial 3×2 grid, Pull-to-Refresh, 10+ new remote shelves (including live YouTube Music `FEmusic_new_releases`), and upgraded the entire app to **Pure Liquid Glass**.
- **`v1.9.0`** — Finger-tracking iridescent Liquid Glass droplet bottom bar pill (live horizontal drag + snap), full Audio/Video download manager with instant OkHttp Cancel + Active Downloads section + Delete controls, 3D interactive SkyWave Wrapped cards with #1 song auto-play & Spotify-style 1080×1920 WhatsApp Status PNG sharing (also available on every song), persistent custom user avatar photo in Home top-right header & Profile sheet, faster animations, and expanded full Hot Features update popup.
- **`v1.8.1`** — Full-app Sky Blue Liquid Glass overhaul (Auth screen with aurora orbs, Edit Profile glass modal, crisp high-contrast Mini-Player capsule, iridescent sliding bottom nav lens pill synced live with `HorizontalPager`), 15+ new Home Feed shelves (Telugu, Hindi, Kannada, Punjabi, English Pop, Recently Played, Romantic, 90s Classics, AR Rahman/Ilaiyaraaja, Party, Workout, Late Night, Lo-Fi, Acoustic, Indie, Devotional), and silky GPU-only scroll-collapse animations.
- **`v1.8.0`** — Added editable Settings Profile Card (avatar picker, display name, `@handle`, badge), redesigned Library screen (2×2 collage playlist artwork, search, sort pill, filters, quick tiles, pinned Liked Songs), and redesigned centered Liquid Glass Update Available popup inspired by LastWave v6.0.0 (`Update now`, `Later`, `View on GitHub`, `Skip this version`).
- **`v1.7.7`** — Fixed negative corner radius crash (`Spring.DampingRatioNoBouncy` + `.coerceAtLeast(0.dp)`), added `ANDROID_MUSIC`/`TV_EMBED` clients + muxed video priority + HTTP 403/410 auto-retry, expanded Home Feed with 19 language/mood chips & parallel Tamil/Malayalam/Positive Vibes shelves, added stop-on-swipe from Recent Apps, Video Picture-in-Picture (PiP), and Liquid Glass Home Screen Music Widget.
- **`v1.7.6`** — Fixed GitHub Actions overwriting `v1.7.5` with a stale `v1.7.4` APK (removed duplicate release step in `android-ci.yml` + added strict tag/version gates), added dedicated `ic_stat_skywave` monochrome vector notification icon, wrapped `MediaSessionService.onUpdateNotification()` in safe `try/catch`, and shipped verified `ACCESS_WIFI_STATE` + `C.WAKE_MODE_LOCAL` + on-screen crash log viewer.
- **`v1.7.5`** — Fixed in-app update loop (immutable versioned release URL, unique APK cache filename, `getPackageArchiveInfo` version check), added `ACCESS_WIFI_STATE` + `C.WAKE_MODE_LOCAL` + non-colliding `startForeground` handling, added on-screen previous crash log viewer, and embedded website URL (`https://skywave-app.vercel.app`) across releases & Supabase.
- **`v1.7.4`** — Added `CoroutineExceptionHandler` & crash file logger, guarded `MediaSessionService.onCreate` & strictly positive `audioSessionId`, fixed `HorizontalPager` offset alignment, and rebuilt in-app APK updater with persistent `StateFlow` scope.
- **`v1.7.3`** — Fixed music playback crash (`android.colorized` Boolean fix, safe foreground service & audio FX/prepare guards), fixed Home → Search bottom navigation bug (`settledPage` + direct multi-tab jump), added `beyondViewportPageCount = 1` & stable pager keys, and added Spotify/YouTube Music playlist URL importer directly inside the Library screen.
- **`v1.7.2`** — Fixed music playback crash / auto-exit (`onStartCommand` safe `startForeground` + icon fix), fixed black/invisible text on dark backgrounds (`LocalContentColor`), upgraded 40 live motion backgrounds with aurora waves, enhanced YouTube/Spotify importer UX, and stripped raw markdown from in-app update notes.
- **`v1.7.1`** — Redesigned instant-on animated logo splash intro (frame-1 spring pop, diagonal shimmer, sonar ripple rings & dancing equalizer bars).
- **`v1.7.0`** — Added 13 languages (English + 12 Indian languages), 40 anime/classic live animated backgrounds, YouTube & Spotify playlist importer, and swipeable `HorizontalPager` + scroll-collapsing bottom navigation bar.
- **`v1.6.2`** — Fixed Supabase email confirmation redirect (`localhost:3000`) with `skywave://auth-callback` deep link & Liquid Glass callback page.
- **`v1.6.1`** — Permanent release keystore (`my-upload-key.jks` + GitHub Secrets) enabling conflict-free in-place updates forever.
- **`v1.6.0`** — True 100% in-app APK downloader & `FileProvider` installer with Cancel button, integrity check & Android 8+ permission flow.
- **`v1.5.0`** — Eliminated 2s cold-start black screen, added 2s animated splash intro, integrated Supabase Email/Password Auth & session persistence.
- **`v1.4.0`** — Fixed JioSaavn empty search bug (2-step `autocomplete.get` → `song.getDetails`), added dual-source updater (Supabase + GitHub Releases API).
- **`v1.3.0`** — Fixed `"Stream issue • Tap to retry"` (`VISIONOS`/`ANDROID_VR` headers, `302` probe) and added `+9 dB LoudnessEnhancer` amplifier.
- **`v1.2.0`** — Google Search Console SEO & `sitemap.xml`, `app_releases` schema alignment.
- **`v1.1.0`** — HLS `MergingMediaSource` synced audio/video fix & colorized OriginOS capsule extras.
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
&nbsp;
[![Support](https://img.shields.io/badge/Support-Help_Guide-10B981?style=flat-square&logo=handshake)](./SUPPORT.md)

**Copyright © 2026–2027 HariharasudhanRamesh (Effective January 2, 2027) • Licensed under the [Apache License 2.0](./LICENSE) • See [NOTICE](./NOTICE)**

</div>
