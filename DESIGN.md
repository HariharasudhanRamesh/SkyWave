# SkyWave Design System (`DESIGN.md`)

**Version:** `v4.5.4` (2027 Edition)  
**Package:** `com.aistudio.skywave.mkrxqz`  
**Stack:** Kotlin · Jetpack Compose · Material 3 · Media3 ExoPlayer · Web (`website/index.html`)  
**Aesthetic:** **Sky Blue Pure Liquid Glass** — translucent multi-layered aurora glass, organic pebble geometry, crisp specular edge rims, compact Apple Music / Spotify density, and high-contrast readable typography.

---

## 1. Color Palette

Source: [`Color.kt`](app/src/main/java/com/example/ui/theme/Color.kt) & [`Theme.kt`](app/src/main/java/com/example/ui/theme/Theme.kt)

### Signature Sky Blue Brand Tokens
| Token | Hex | Role |
|---|---|---|
| `SkyBluePrimary` | `#38BDF8` | Primary interactive accent, active pills, indicators |
| `SkyBlueBright` | `#7DD3FC` | Specular highlights, icons, secondary aurora glow |
| `SkyBlueDeep` | `#0284C7` | Deep brand accent & light-mode primary |
| `SkyBlueContainer` | `#0C4A6E` | Dark tonal containers, selected chip fill |
| `SkyBlueSoft` | `#BAE6FD` | On-container text, optical rim tint |

### Surface Themes
| Role | Midnight Glass (Default Dark) | OLED Pure Black | Sky Daylight (Light) |
|---|---|---|---|
| Background | `#050B14` (`MidnightBg`) | `#000000` (`OledBg`) | `#F2F8FD` (`LightSkyBg`) |
| Surface | `#0B1422` (`MidnightSurface`) | `#070C14` (`OledSurface`) | `#FFFFFF` (`LightSkySurface`) |
| Surface Elevated | `#121F33` | `#0F1826` | `#E6F2FC` |
| Surface Variant | `#17273F` | `#0F1826` | `#D8ECFB` |
| Primary Text | `#F0F7FF` | `#F0F7FF` | `#0A1929` |
| Secondary Text | `#94ADC8` | `#94ADC8` | `#47637E` |
| Backdrop Top | `#09223E` | `#04101F` | `#D5EEFD` |
| Backdrop Bottom | `#030914` | `#000000` | `#F2F8FD` |

### Semantic Colors
| Token | Dark Hex | Light Hex | Usage |
|---|---|---|---|
| `SuccessMint` | `#34D399` | `#34D399` | Verified probes, HTTP 200/206, live indicators |
| `DangerCoral` | `#FB7185` | `#E11D48` | Stream error banner, delete actions |
| `WarningAmber` | `#FBBF24` | `#FBBF24` | Warnings, fallbacks, retry states |

### Accent Presets (`AccentPreset`)
Source: [`Models.kt`](app/src/main/java/com/example/model/Models.kt)

| Preset | Primary | Secondary | Container |
|---|---|---|---|
| **Sky Blue** *(default)* | `#38BDF8` | `#7DD3FC` | `#0C4A6E` |
| **Ice Cyan** | `#22D3EE` | `#67E8F9` | `#164E63` |
| **Ocean Azure** | `#0EA5E9` | `#38BDF8` | `#075985` |
| **Glacial Blue** | `#60A5FA` | `#93C5FD` | `#1E3A8A` |

### Dynamic Artwork Tinting
When enabled, sampled album artwork hues smoothly blend into the theme via `animateColorAsState(..., tween(650))`:
- Primary accent: `lerp(basePrimary, dynamicArtColor, 0.36f)`
- Secondary accent: `lerp(baseSecondary, dynamicArtColor, 0.24f)`
- Backdrop top: `lerp(backdropTopBase, dynamicArtColor, 0.20f)` dark / `0.14f` light (`tween(550)`)

---

## 2. Liquid Glass Material Tokens (`SkyWaveGlassTokens`)

Provided globally via `LocalSkyWaveGlass`. `glassIntensity` is clamped to **`0.32f .. 1.0f`** (default `0.72f`).

### Triple-Orb Aurora Backdrop (`SkyWaveBackdrop`)
Vertical gradient (`backdropTop` → `backdropBottom`) layered with 3 lightweight GPU radial gradient lenses:
1. Top-left (`0.16w, 0.06h`, `r = 0.90w`): Primary accent @ `28%` dark / `18%` light
2. Right-mid (`0.94w, 0.34h`, `r = 0.78w`): Secondary bright accent @ `16%` dark / `12%` light
3. Bottom-left (`0.26w, 0.88h`, `r = 0.80w`): Prism violet `#A78BFA` @ `13%` dark / `8%` light

### Fluid Pebble Card (`LiquidGlassCard`)
- **Default Shape:** `RoundedCornerShape(34.dp)`
- **Dark Fill (Linear Diagonal Gradient):** `#1D4E7A` → `#0A223D` → `#111C3B`
  - Standard alphas: `0.44` / `0.30` / `0.36`
  - Strong alphas: `0.72` / `0.56` / `0.64`
- **Light Fill (Linear Diagonal Gradient):** `#FFFFFF` → `#E0F2FE` → `#EDE9FE`
- **Optical Fading Rim:** `0.75.dp` (standard) / `0.9.dp` (strong) gradient border:
  `White (38%/24%)` → `accentBright (30%/16%)` → `Transparent` → `#A78BFA (18%/6%)` → `accentBright (14%/20%)`
  *(Dissolves along mid-edges so cards feel fluid rather than rigid rectangles.)*

### Liquid Glass Dialog (`LiquidGlassDialog`)
- **Corner Radius:** `36.dp` (always clamped with `.coerceAtLeast(0.dp)`)
- **Enter Motion:** Scale `0.86f → 1f` (`Spring.DampingRatioLowBouncy`, `StiffnessMediumLow`) + Alpha `0f → 1f` (`tween(180)`)
- **Local PiP State:** Exposed via `LocalIsInPip` so Video Mode switches to edge-to-edge full-width PiP.

---

## 3. Typography Scale

Source: [`Type.kt`](app/src/main/java/com/example/ui/theme/Type.kt)  
**Default Family:** `Plus Jakarta Sans` (20 locally bundled selectable fonts including `Sora`, `Inter`, `Outfit`, `Space Grotesk`, `DM Sans`, `Manrope`, `Rubik`, `Work Sans`, `IBM Plex Sans`, `Montserrat`, `Nunito`, `Quicksand`, `Raleway`, `Bricolage Grotesque`, `Fraunces`, `Playfair Display`, `Space Mono`, `JetBrains Mono`).  
**Diagnostics / Technical Badges:** `JetBrains Mono`.

| Tier | Style | Size | Line Height | Weight | Tracking | Typical Usage |
|---|---|---|---|---|---|---|
| **Large** | `displaySmall` | `22.sp` | `27.sp` | Bold | `-0.4.sp` | Screen titles, hero stats |
| **Large** | `headlineMedium` | `19.sp` | `24.sp` | Bold | `-0.25.sp` | Section headers |
| **Large** | `headlineSmall` | `16.5.sp` | `21.sp` | SemiBold | `0.sp` | Modal headers |
| **Large** | `titleLarge` | `15.sp` | `20.sp` | Bold | `0.sp` | Card & dialog titles |
| **Medium** | `titleMedium` | `13.5.sp` | `18.sp` | SemiBold | `0.sp` | Track rows, settings rows |
| **Medium** | `titleSmall` | `12.5.sp` | `17.sp` | Medium | `0.sp` | Secondary titles, tabs |
| **Medium** | `bodyLarge` | `13.sp` | `18.sp` | Normal | `0.sp` | Primary body copy |
| **Medium** | `bodyMedium` | `12.sp` | `16.5.sp` | Normal | `0.sp` | Descriptions, recent search |
| **Medium** | `labelLarge` | `11.5.sp` | `15.sp` | SemiBold | `0.sp` | Buttons, nav labels |
| **Small** | `bodySmall` | `11.sp` | `14.5.sp` | Normal | `0.sp` | Artist/album subtitles |
| **Small** | `labelMedium` | `10.sp` | `13.sp` | Medium | `0.sp` | Chips, status pills |
| **Small** | `labelSmall` | `9.5.sp` | `12.sp` | Medium | `0.sp` | Timestamps, signal badges |

---

## 4. Shapes & Geometry

Material 3 `Shapes` in [`Theme.kt`](app/src/main/java/com/example/ui/theme/Theme.kt):

| Scale | Radius | Usage |
|---|---|---|
| `extraSmall` | `10.dp` | Tiny tags, badges |
| `small` | `14.dp` | List highlights, log cards |
| `medium` | `20.dp` | Artwork tiles, input fields |
| `large` | `26.dp` | Modals, sheets, mini-player |
| `extraLarge` | `32.dp` | Hero cards, bottom docks |
| *Pebble Card* | `34.dp` | `LiquidGlassCard` default |
| *Glass Dialog* | `36.dp` | `LiquidGlassDialog` default |
| *Pill* | `50%` / `CircleShape` | Filter chips, nav lens, icon pills |

---

## 5. Navigation & Core Components

- **4 Main Tabs (`SkyWaveTab`)**: `Feed` (`Home`), `Stats` (`BarChart`), `Search` (`Search`), `Library` (`LibraryMusic`) — synced via `HorizontalPager` with a finger-tracking iridescent droplet pill indicator and scroll-reactive bottom bar collapse.
- **Mini-Player & Now Playing (`NowPlayingSheet.kt`):**
  - Song ↔ Video toggle pill at top preserving exact timestamp.
  - Interactive signal-path / error pill (`Stream issue • Tap to retry`) with 1-tap refresh icon (`↻`) and **Log** button (`StreamDiagnosticsDialog`, monospace root-cause trace).
  - Compact action pills: `Best part`, Volume slider pill, Speed cycle (`1x`), `A-B` loop, and glowing **SkyWave AI** orb (`SkyWaveAiAssistantSheet` with Voice Mic + auto-language detection).
- **Diagnostics & Settings (`SettingsSubPages.kt`):**
  - Grouped inside `LiquidGlassCard` containers with `SettingSectionHeader`, `SettingToggleRow`, and monospace `StreamDiagnosticsDialog` entries (`SuccessMint` for OK, `DangerCoral` for errors).
- **Widgets Studio:** 10 real Android Home Screen widgets (`4×1`, `4×2`, `2×1`, `2×2`) with `52×52` artwork preview thumbnails, size pills, and 1-tap pinning.
- **Live Backgrounds & Ambient Studio:** 20 bundled HD looping MP4 wallpapers + 40 curated motion themes + 20 offline 48 kHz AAC ambient soundscapes (auto-paused in background).
- **Localization:** 13 languages (`en`, `ta`, `hi`, `te`, `ml`, `kn`, `bn`, `mr`, `gu`, `pa`, `or`, `as`, `ur`) via `LocalSkyWaveStrings`.

---

## 6. Motion & Crash-Safety Invariants

- **Never allow negative corner radius:** Every dynamic/animated `RoundedCornerShape` radius (especially bottom sheet / player collapse transitions) **must** be clamped with `.coerceAtLeast(0.dp)` (or `.coerceAtLeast(0f)` in Px).
- **Corner animations:** Use `Spring.DampingRatioNoBouncy` or `tween(...)` — never bouncy springs on radii.
- **Contrast:** Always bind text inside dark glass surfaces to `LocalContentColor` / `#F0F7FF` or `#94ADC8` (never hardcoded black on dark glass).
- **Performance:** Keep scroll-collapse & droplet animations GPU-only (`graphicsLayer`), throttle progress ticks, and key all `LazyColumn` / `LazyRow` items stably.
- **Zero-Network Static Rendering:** Core app UI and ambient/wallpaper assets stay responsive offline; remote artwork fades in quickly (`90ms` crossfade, RGB_565, 28% RAM / 128 MB disk cache).

---

## 7. Web Design Parity (`website/index.html` & `docs/index.html`)

- **Palette:** Deep ocean `#030B1A` → `#071A33` → `#0A294D`, aurora orbs `#0EA5E9`, `#38BDF8`, `#7DD3FC`, `#22D3EE`, accent mint `#34D399`.
- **Glass CSS:** `backdrop-filter: blur(22px) saturate(185%)`, specular 1px gradient borders (`rgba(186,230,253,0.42)` → `rgba(56,189,248,0.14)`).
- **HTML Hygiene:** Pure ASCII (`NON_ASCII_BYTES=0`, use HTML entities like `&mdash;`, `&bull;`, `&rarr;`), JSON-LD `SoftwareApplication` schema, and `v4.5.4` media only (`OLD_IMG_REFS=0`).
- **Media Pack:** Showcase posters & AI-narrated walkthrough videos live in [`assets/showcase-v454/`](assets/showcase-v454/).
