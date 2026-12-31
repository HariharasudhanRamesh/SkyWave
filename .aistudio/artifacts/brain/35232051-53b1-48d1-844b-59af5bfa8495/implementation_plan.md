# SkyWave Background Playback, Synced Video & Vivo Origin Island Upgrade

This upgrade unifies SkyWave's playback engine inside a persistent foreground media service so online Audio + HD Video streaming stays synced, survives lock screen and swipe-away from Recent Apps, surfaces rich system media notifications with Favorite and Close controls, and integrates Vivo OriginOS Live Capsule / Origin Island metadata with an interactive preview card in Settings.

## User Review & Critical Decisions

> [!IMPORTANT]
> All four clarifying choices have been confirmed and lock the scope below. No app renaming, product flavors, or destructive UI changes will be made — your existing SkyWave branding, Sky Blue Liquid Glass theme, Room database, and 12-category Settings stay completely intact.

- **Confirmed — Keep SkyWave identity**: Upgrade this existing SkyWave app (`com.aistudio.skywave.mkrxqz`) directly rather than rebranding to Blast Play or altering Gradle flavors/signing configs.
- **Confirmed — Enhanced InnerTube Stream Resolver**: Build the 6-hour in-memory cache, automatic HTTP 403 re-fetch, and separate adaptive Video + Audio stream pairing on top of the existing multi-source InnerTube + Piped + Invidious + Saavn client (keeping builds fast and avoiding external JitPack dependency failures).
- **Confirmed — One-Time Permission Onboarding**: Show a polite Liquid Glass onboarding sheet once on first launch requesting Notification permission (Android 13+) and optional Battery Optimization exclusion with Vivo/iQOO background tips.
- **Confirmed — Origin Island Card Everywhere**: Display the Vivo Origin Island settings card and interactive capsule preview in Settings → Appearance on all devices, paired with a live Vivo / OriginOS detection badge.

> [!NOTE]
> Play Store & Play Protect compliance: Only standard media playback permissions (`INTERNET`, `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`, and optional `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) are declared — no broad storage permissions or dynamic code loading.

---

## 1. Overview & Core Concept

- **What It Does**: Moves actual playback ownership into a single persistent foreground `MediaSessionService`, fixes silent/missing HD video via synced dual-track merging, adds a 6-hour stream cache with automatic HTTP 403 recovery, upgrades the system media notification with high-res artwork and Favorite/Close controls, adds a first-launch permissions sheet, and enables Vivo OriginOS Live Capsule / Origin Island compatibility.
- **Target Experience**: Listeners on Vivo/iQOO OriginOS and standard Android phones get uninterrupted lock-screen and background music, instant Song ↔ Video toggling without losing position, and one-tap return to the Now Playing screen from the notification or capsule.
- **Key Value**: Right now the app keeps a separate in-activity ExoPlayer detached from the background service — unifying them makes every background, lock-screen, Bluetooth, notification, and Origin Island feature genuinely work on real installed APKs.

---

## 2. User Experience & Visual Design

- **Key User Flows**:
  1. **First Launch After Install**: After the home screen renders, a Sky Blue Liquid Glass onboarding sheet appears once with two clear steps: **Enable Media Notifications** (status badge updates live when granted) and **Allow Unrestricted Background Playback** (highlights Vivo/iQOO OriginOS tips and lets the user skip or continue anytime).
  2. **Seamless Audio ↔ Video Playback**: Tapping **Video** resolves crisp adaptive MP4/WebM video (up to 1080p) merged with matching adaptive audio so sound is always perfectly synced. Toggling back to **Song** or switching back to **Video** keeps the exact playback timestamp.
  3. **Background, Lock Screen & Swipe-Away**: Locking the screen, switching apps, or swiping SkyWave away from Recent Apps keeps music playing seamlessly while playing; pausing and swiping away stops the service cleanly.
  4. **Rich Notification & Now Playing Deep Link**: The system shade and lock screen show high-resolution album artwork, title, artist, album, real-time scrubbable seekbar, **Previous**, **Play/Pause**, **Next**, **Favorite/Like**, and **Close/Stop**. Tapping the notification opens SkyWave directly to the expanded Now Playing sheet.
  5. **Vivo Origin Island / Live Capsule**: When playing on Vivo/iQOO OriginOS devices, compatible capsule metadata and Android 15+ Live Update notification flags surface the compact capsule (thumbnail, title, live equalizer indicator) and expandable media card (art, progress bar, controls). Inside **Settings → Appearance**, the new **Origin Island & Live Capsule** card lets users toggle it on/off and tap to preview both the **Collapsed Capsule** and **Expanded Island Card** in real time using SkyWave's Liquid Glass styling.
- **Visual Identity & Theme**:
  - Strictly preserves SkyWave's **Sky Blue** (`#38BDF8` / `#7DD3FC`) Liquid Glass aesthetic, bundled Google Fonts typography, spring animations, and `48.dp` accessible touch targets.
- **Interactive Feedback & Motion**:
  - Live permission checkmarks, animated equalizer bars inside the collapsed capsule preview, smooth spring expand/collapse between mini-capsule and expanded card preview, and instant Favorite heart state sync between the Now Playing sheet and the system media notification.

---

## 3. Key Product Decisions & Trade-Offs

- **Single ExoPlayer inside `MediaSessionService`**
  - *Chosen Approach*: Consolidate playback, audio effects session ID, caching (`SimpleCache` + `CacheDataSource.Factory`), and `MergingMediaSource` inside the foreground service; UI connects via a `MediaController` and shared runtime bridge.
  - *Why*: Eliminates the current split-player bug so lock screen, swipe-away, Bluetooth/headset buttons, audio focus, and Origin Island always control the real audio stream.
  - *Alternatives Considered*: Keeping an activity-scoped ExoPlayer — rejected because Android terminates background playback and notifications show stale state.
- **Adaptive Video + Audio Merging with 6-Hour Stream Cache**
  - *Chosen Approach*: Parse both adaptive video-only streams (360p–1080p) and muxed streams from InnerTube, cache resolved results in memory for 6 hours, and transparently force-refresh if ExoPlayer receives HTTP 403.
  - *Why*: Fixes silent/low-resolution video playback and cuts repeat resolve latency while avoiding fragile external JitPack dependencies.
- **Safe Vivo/OriginOS Detection & Graceful Fallback**
  - *Chosen Approach*: Detect Vivo/iQOO brand and OriginOS system properties via safe reflection guarded by fallbacks; apply standard Android `MediaSession` + compatible Live Capsule / Live Updates notification extras so non-Vivo devices behave identically with zero crashes.
  - *Why*: Works reliably across OriginOS 4/5/6 and stock Android 13–16 alike.

---

## 4. Technical Architecture & Data Strategy

```
┌──────────────────────────────────────────────────────────────────────┐
│                         SkyWave Compose UI                           │
│  ┌─────────────────────┐  ┌──────────────────┐  ┌─────────────────┐  │
│  │ First-Launch        │  │ Now Playing &    │  │ Settings →      │  │
│  │ Permission Sheet    │  │ Mini-Player      │  │ Appearance:     │  │
│  │ (Notif + Battery)   │  │ (Deep-link open) │  │ Origin Island   │  │
│  └──────────┬──────────┘  └────────┬─────────┘  │ Card + Preview  │  │
│             │                      │            └────────┬────────┘  │
└─────────────┼──────────────────────┼─────────────────────┼───────────┘
              │                      │                     │
              ▼                      ▼                     ▼
      ┌──────────────┐     ┌──────────────────┐    ┌───────────────┐
      │ DataStore    │     │ PlayerController │    │ VivoOrigin    │
      │ Preferences  │◄───►│ (MediaController │    │ Helper &      │
      │ (flags +     │     │  + UI StateSync) │    │ IslandManager │
      │  island on)  │     └────────┬─────────┘    └───────┬───────┘
      └──────────────┘              │                      │
                                    ▼                      ▼
                    ┌──────────────────────────────────────────┐
                    │      SkyWavePlaybackService (FGS)        │
                    │  • ExoPlayer + SimpleCache (256 MB LRU)  │
                    │  • MergingMediaSource (Video + Audio)    │
                    │  • WakeLock/WifiLock + Noisy + Focus     │
                    │  • Custom Notification: Like & Close     │
                    │  • onTaskRemoved playback survival       │
                    └────────────────────┬─────────────────────┘
                                         │
                                         ▼
                    ┌──────────────────────────────────────────┐
                    │      StreamResolver (6h Cache + 403)     │
                    │  • Adaptive Audio (m4a/opus)             │
                    │  • Adaptive Video (360p–1080p) + Audio   │
                    │  • Multi-source fallback + Diagnostics   │
                    └──────────────────────────────────────────┘
```

- **Manifest & System Wiring**:
  - Add `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` alongside existing playback/notification permissions, declare `MediaButtonReceiver` intent filters for hardware/Bluetooth keys, keep `android:foregroundServiceType="mediaPlayback"` and safe `<queries>` entries.
- **Persistent Preferences (DataStore)**:
  - Add `onboardingPermissionsCompleted` (shows the permission sheet once), `originIslandEnabled` (default `true`), and `originIslandShowWaveform` (default `true`).
- **Interactive State Mapping**:
  - **Stream Resolution & Recovery**: `PlayerController` asks `StreamResolver` for cached/fresh URLs → sends audio or paired `(video, audio)` to `SkyWavePlaybackService` → service builds `MergingMediaSource` for adaptive video or progressive/HLS source for audio → on HTTP 403, `StreamResolver.invalidate(videoId)` triggers one seamless force-refresh preserving position.
  - **Notification Actions & Like Sync**: Custom `CommandButton` actions (`ACTION_TOGGLE_LIKE`, `ACTION_STOP_CLOSE`) route from the system notification/lock screen directly back into `SkyWaveViewModel` Room persistence so the heart icon stays synced everywhere.
  - **Deep Link Open**: Tapping the notification or Origin Island card fires a `singleTop` Intent with an extra flag (`EXTRA_OPEN_NOW_PLAYING`), handled in both `onCreate` and `onNewIntent` to smoothly expand the full Now Playing sheet.
  - **Origin Island Updates**: `OriginIslandManager` listens to playback state, metadata changes, and periodic position ticks, updating capsule notification extras when enabled and dismissing cleanly when playback stops or the service destroys.
  - **Interactive Preview Card**: Users can toggle Origin Island on/off and tap the preview card in Settings → Appearance to flip between the collapsed live capsule and expanded media card with live track info (or a graceful SkyWave sample preview when idle).
