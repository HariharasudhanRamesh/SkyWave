package com.example.ui.components

/**
 * SkyWave v3.0.0 Feature Catalog Expansion:
 * - 100 Brand-New Working Features (f91..f190) across 10 curated categories.
 * - 20 Real Android OS Integration Features (a01..a20) invoking official Android APIs.
 * Combined with upgraded f01..f90 = 210 live interactive features inside SkyWave Glass Lab!
 */
val SKYWAVE_V3_NEW_100_FEATURES: List<LabFeatureItem> = listOf(
    // 1. Performance & Speed Engine (f91..f100)
    LabFeatureItem("f91_flush_img_cache", "91. Flush Image Memory Cache", "Clears Coil RAM cache for instant memory headroom", "Speed & Engine", isAction = true, badge = "NEW"),
    LabFeatureItem("f92_img_cache_size", "92. Check Image Disk Cache", "Scans exact MB used by cached album artwork", "Speed & Engine", isAction = true, badge = "NEW"),
    LabFeatureItem("f93_ram_monitor", "93. Live RAM Usage Check", "Shows current JVM heap used vs max MB", "Speed & Engine", isAction = true, badge = "NEW"),
    LabFeatureItem("f94_prewarm_dns", "94. Pre-Warm Stream Servers", "Warms DNS/TLS sockets for YouTube & JioSaavn", "Speed & Engine", isAction = true, badge = "NEW"),
    LabFeatureItem("f95_fast_crossfade", "95. Turbo 120ms Art Fade", "Snappy artwork transitions with zero scroll lag", "Speed & Engine", badge = "NEW"),
    LabFeatureItem("f96_low_ram_mode", "96. Low-RAM Smooth Mode", "Reduces heavy offscreen overlays on 4GB phones", "Speed & Engine", defaultOn = false, badge = "NEW"),
    LabFeatureItem("f97_hw_layer_boost", "97. GPU Layer Boost", "Keeps animated pills on hardware render layers", "Speed & Engine", badge = "NEW"),
    LabFeatureItem("f98_smart_prebuffer", "98. Smart Pre-Buffer Hint", "Keeps next track stream metadata warm in memory", "Speed & Engine", badge = "NEW"),
    LabFeatureItem("f99_reduced_motion", "99. Reduced Motion Mode", "Shortens UI springs for instant snappy feel", "Speed & Engine", defaultOn = false, badge = "NEW"),
    LabFeatureItem("f100_gc_hint", "100. Optimize App Memory", "Requests safe garbage collection & cache trim", "Speed & Engine", isAction = true, badge = "NEW"),

    // 2. Network & Connectivity Pro (f101..f110)
    LabFeatureItem("f101_net_status", "101. Live Network Inspector", "Shows Wi-Fi / 5G / Offline & downlink speed", "Network Pro", isAction = true, badge = "NEW"),
    LabFeatureItem("f102_ping_ytm", "102. Ping YouTube Music", "Measures live HTTPS latency to music.youtube.com", "Network Pro", isAction = true, badge = "NEW"),
    LabFeatureItem("f103_ping_saavn", "103. Ping JioSaavn CDN", "Measures live HTTPS latency to JioSaavn 320k API", "Network Pro", isAction = true, badge = "NEW"),
    LabFeatureItem("f104_ping_supabase", "104. Ping Supabase Cloud", "Verifies live cloud updater & auth endpoint", "Network Pro", isAction = true, badge = "NEW"),
    LabFeatureItem("f105_auto_retry_net", "105. Auto-Retry on Reconnect", "Automatically reloads Home when signal returns", "Network Pro", badge = "NEW"),
    LabFeatureItem("f106_data_saver_96k", "106. Data Saver Audio (96k)", "Applies 96 kbps AAC quality to save mobile data", "Network Pro", isAction = true, badge = "NEW"),
    LabFeatureItem("f107_wifi_hd_audio", "107. Studio High Audio (320k)", "Applies High / Lossless preference for streaming", "Network Pro", isAction = true, badge = "NEW"),
    LabFeatureItem("f108_metered_check", "108. Check Metered Data", "Detects whether current connection is metered", "Network Pro", isAction = true, badge = "NEW"),
    LabFeatureItem("f109_refresh_net", "109. Force Re-Check Signal", "Refreshes ConnectivityManager state immediately", "Network Pro", isAction = true, badge = "NEW"),
    LabFeatureItem("f110_open_net_panel", "110. Switch Wi-Fi / Mobile", "Opens Android floating Internet panel", "Network Pro", isAction = true, badge = "NEW"),

    // 3. Smart Audio & DSP Lab (f111..f120)
    LabFeatureItem("f111_speed_050", "111. Speed 0.50x (Ultra Slow)", "Half-speed slowed+reverb listening feel", "Audio DSP Lab", isAction = true, badge = "NEW"),
    LabFeatureItem("f112_speed_100", "112. Speed 1.00x (Reset)", "Restores standard natural playback tempo", "Audio DSP Lab", isAction = true, badge = "NEW"),
    LabFeatureItem("f113_speed_175", "113. Speed 1.75x (Rapid)", "Fast speech & study lecture playback", "Audio DSP Lab", isAction = true, badge = "NEW"),
    LabFeatureItem("f114_speed_200", "114. Speed 2.00x (Double)", "Maximum 2x speed audio playback", "Audio DSP Lab", isAction = true, badge = "NEW"),
    LabFeatureItem("f115_pitch_090", "115. Pitch 0.90 (Deep Vibe)", "Slightly lowers vocal pitch for warm bass vibe", "Audio DSP Lab", isAction = true, badge = "NEW"),
    LabFeatureItem("f116_pitch_100", "116. Pitch 1.00 (Natural)", "Resets playback pitch to studio original", "Audio DSP Lab", isAction = true, badge = "NEW"),
    LabFeatureItem("f117_pitch_110", "117. Pitch 1.10 (Bright)", "Nightcore-style bright vocal pitch shift", "Audio DSP Lab", isAction = true, badge = "NEW"),
    LabFeatureItem("f118_cf_off", "118. Crossfade Off (0s)", "Switches to clean gapless hard-cut transitions", "Audio DSP Lab", isAction = true, badge = "NEW"),
    LabFeatureItem("f119_cf_12s", "119. Crossfade 12s (DJ Mix)", "Extended seamless club-style track blend", "Audio DSP Lab", isAction = true, badge = "NEW"),
    LabFeatureItem("f120_toggle_silence", "120. Toggle Skip Silence", "Automatically jumps over dead silent audio gaps", "Audio DSP Lab", isAction = true, badge = "NEW"),

    // 4. Sleep, Focus & Timers (f121..f130)
    LabFeatureItem("f121_sleep_5m", "121. Sleep Timer: 5 Min", "Quick auto-pause countdown after 5 minutes", "Focus & Sleep", isAction = true, badge = "NEW"),
    LabFeatureItem("f122_sleep_10m", "122. Sleep Timer: 10 Min", "Auto-pause countdown after 10 minutes", "Focus & Sleep", isAction = true, badge = "NEW"),
    LabFeatureItem("f123_sleep_45m", "123. Sleep Timer: 45 Min", "Auto-pause countdown after 45 minutes", "Focus & Sleep", isAction = true, badge = "NEW"),
    LabFeatureItem("f124_sleep_60m", "124. Sleep Timer: 60 Min", "Full 1-hour bedtime music sleep timer", "Focus & Sleep", isAction = true, badge = "NEW"),
    LabFeatureItem("f125_sleep_90m", "125. Sleep Timer: 90 Min", "Extended 90-minute deep sleep cycle timer", "Focus & Sleep", isAction = true, badge = "NEW"),
    LabFeatureItem("f126_sleep_eot", "126. Stop After Current Song", "Pauses gracefully when this track finishes", "Focus & Sleep", isAction = true, badge = "NEW"),
    LabFeatureItem("f127_sleep_cancel", "127. Cancel Sleep Timer", "Clears any active sleep or Pomodoro countdown", "Focus & Sleep", isAction = true, badge = "NEW"),
    LabFeatureItem("f128_study_20", "128. Study Sprint: 20 Min", "Focused 20-minute study music block", "Focus & Sleep", isAction = true, badge = "NEW"),
    LabFeatureItem("f129_deepwork_50", "129. Deep Work: 50 Min", "Coding / reading deep-focus timer session", "Focus & Sleep", isAction = true, badge = "NEW"),
    LabFeatureItem("f130_nap_20", "130. Power Nap: 20 Min", "Relaxing 20-minute nap auto-stop session", "Focus & Sleep", isAction = true, badge = "NEW"),

    // 5. Global Live Radio & World Music (f131..f140)
    LabFeatureItem("f131_radio_telugu", "131. Telugu Live Radio", "Opens live 24/7 Telugu music streams", "World Live Radio", isAction = true, badge = "NEW"),
    LabFeatureItem("f132_radio_malayalam", "132. Malayalam Live Radio", "Opens live 24/7 Malayalam melody streams", "World Live Radio", isAction = true, badge = "NEW"),
    LabFeatureItem("f133_radio_kannada", "133. Kannada Live Radio", "Opens live Kannada hits & broadcasts", "World Live Radio", isAction = true, badge = "NEW"),
    LabFeatureItem("f134_radio_punjabi", "134. Punjabi Live Radio", "Opens live Punjabi beat & bhangra streams", "World Live Radio", isAction = true, badge = "NEW"),
    LabFeatureItem("f135_radio_english", "135. English Pop 24/7 Live", "Opens non-stop global pop radio streams", "World Live Radio", isAction = true, badge = "NEW"),
    LabFeatureItem("f136_radio_bollywood", "136. Bollywood Live Hits", "Opens trending Hindi film music radio", "World Live Radio", isAction = true, badge = "NEW"),
    LabFeatureItem("f137_radio_jazz", "137. Jazz Lounge 24/7", "Smooth late-night coffeehouse jazz broadcast", "World Live Radio", isAction = true, badge = "NEW"),
    LabFeatureItem("f138_radio_carnatic", "138. Classical Carnatic Live", "Traditional South Indian classical streams", "World Live Radio", isAction = true, badge = "NEW"),
    LabFeatureItem("f139_radio_synth", "139. Synthwave Retro Radio", "80s neon electronic & night-drive radio", "World Live Radio", isAction = true, badge = "NEW"),
    LabFeatureItem("f140_radio_rain", "140. Rain & Sleep Ambience", "Gentle rain & ambient soundscapes live", "World Live Radio", isAction = true, badge = "NEW"),

    // 6. Moods, Eras & Artist Mixes (f141..f150)
    LabFeatureItem("f141_mix_90s_tamil", "141. 90s Tamil Gold", "Nostalgic 1990s evergreen Tamil hits", "Artist & Era Mix", isAction = true, badge = "NEW"),
    LabFeatureItem("f142_mix_2000s", "142. 2000s Kollywood Hits", "Iconic 2000s Tamil cinema anthems", "Artist & Era Mix", isAction = true, badge = "NEW"),
    LabFeatureItem("f143_mix_arr", "143. AR Rahman Magic", "Curated search for AR Rahman masterpieces", "Artist & Era Mix", isAction = true, badge = "NEW"),
    LabFeatureItem("f144_mix_ilaiya", "144. Ilaiyaraaja Symphony", "Timeless Maestro Ilaiyaraaja classics", "Artist & Era Mix", isAction = true, badge = "NEW"),
    LabFeatureItem("f145_mix_anirudh", "145. Anirudh Energy Mix", "High-voltage Anirudh Ravichander hits", "Artist & Era Mix", isAction = true, badge = "NEW"),
    LabFeatureItem("f146_mix_arijit", "146. Arijit Singh Soul", "Emotional Hindi romantic & soul ballads", "Artist & Era Mix", isAction = true, badge = "NEW"),
    LabFeatureItem("f147_mix_drive", "147. Late Night Drive", "Smooth highway cruising playlist search", "Artist & Era Mix", isAction = true, badge = "NEW"),
    LabFeatureItem("f148_mix_rainy", "148. Rainy Day Acoustic", "Unplugged guitars & soothing rainy tunes", "Artist & Era Mix", isAction = true, badge = "NEW"),
    LabFeatureItem("f149_mix_morning", "149. Morning Coffee Indie", "Fresh uplifting indie acoustics for mornings", "Artist & Era Mix", isAction = true, badge = "NEW"),
    LabFeatureItem("f150_mix_party", "150. Party Dance Floor", "High-BPM club & celebration anthems", "Artist & Era Mix", isAction = true, badge = "NEW"),

    // 7. Lyrics & Reading Studio (f151..f160)
    LabFeatureItem("f151_lyr_m500", "151. Lyrics Offset -500ms", "Pulls synced lyrics half a second earlier", "Lyrics Studio", isAction = true, badge = "NEW"),
    LabFeatureItem("f152_lyr_m250", "152. Lyrics Offset -250ms", "Fine-tunes lyrics 250ms earlier", "Lyrics Studio", isAction = true, badge = "NEW"),
    LabFeatureItem("f153_lyr_p250", "153. Lyrics Offset +250ms", "Delays synced lyrics by 250ms", "Lyrics Studio", isAction = true, badge = "NEW"),
    LabFeatureItem("f154_lyr_p500", "154. Lyrics Offset +500ms", "Delays synced lyrics half a second", "Lyrics Studio", isAction = true, badge = "NEW"),
    LabFeatureItem("f155_lyr_100", "155. Lyrics Size 100%", "Resets lyrics text scale to default", "Lyrics Studio", isAction = true, badge = "NEW"),
    LabFeatureItem("f156_lyr_140", "156. Lyrics Size 140% Big", "Large high-visibility karaoke text mode", "Lyrics Studio", isAction = true, badge = "NEW"),
    LabFeatureItem("f157_lyr_roman", "157. Toggle Romanization", "Switches Latin transliteration for lyrics", "Lyrics Studio", isAction = true, badge = "NEW"),
    LabFeatureItem("f158_lyr_trans", "158. Toggle Translation", "Shows or hides translated lyric lines", "Lyrics Studio", isAction = true, badge = "NEW"),
    LabFeatureItem("f159_lyr_blur", "159. Toggle Inactive Blur", "Blurs non-active lines for cinema focus", "Lyrics Studio", isAction = true, badge = "NEW"),
    LabFeatureItem("f160_lyr_autosave", "160. Toggle Auto-Save .LRC", "Saves synced lyrics offline with downloads", "Lyrics Studio", isAction = true, badge = "NEW"),

    // 8. Themes, Visuals & OLED Pro (f161..f170)
    LabFeatureItem("f161_theme_mid", "161. Theme: Midnight Glass", "Applies signature deep sky-blue dark theme", "Themes & OLED", isAction = true, badge = "NEW"),
    LabFeatureItem("f162_theme_oled", "162. Theme: OLED True Black", "Battery-saving pure #000000 AMOLED surface", "Themes & OLED", isAction = true, badge = "NEW"),
    LabFeatureItem("f163_theme_light", "163. Theme: Daylight Frost", "Crisp bright frosted glass light mode", "Themes & OLED", isAction = true, badge = "NEW"),
    LabFeatureItem("f164_tog_art_tint", "164. Toggle Dynamic Art Tint", "Blends ambient glow from active album cover", "Themes & OLED", isAction = true, badge = "NEW"),
    LabFeatureItem("f165_tog_compact", "165. Toggle Compact Rows", "Shows more tracks per screen height", "Themes & OLED", isAction = true, badge = "NEW"),
    LabFeatureItem("f166_tog_sigpath", "166. Toggle Signal Path Chip", "Shows live codec/source pill inside player", "Themes & OLED", isAction = true, badge = "NEW"),
    LabFeatureItem("f167_tog_gpublr", "167. Toggle GPU Blur Engine", "Switches frosted hardware blur pipeline", "Themes & OLED", isAction = true, badge = "NEW"),
    LabFeatureItem("f168_tog_keepon", "168. Toggle Player Keep-On", "Prevents display sleep during Now Playing", "Themes & OLED", isAction = true, badge = "NEW"),
    LabFeatureItem("f169_tog_canvas", "169. Toggle Canvas Loop", "Animates ambient cover art motion loop", "Themes & OLED", isAction = true, badge = "NEW"),
    LabFeatureItem("f170_tog_livebg", "170. Toggle Live Backgrounds", "Quickly pauses/resumes animated backgrounds", "Themes & OLED", isAction = true, badge = "NEW"),

    // 9. Social, Library & Export Tools (f171..f180)
    LabFeatureItem("f171_copy_yt_url", "171. Copy YouTube Watch URL", "Copies direct YouTube link of playing track", "Social & Export", isAction = true, badge = "NEW"),
    LabFeatureItem("f172_copy_title", "172. Copy Track Title Only", "Copies just the active song name", "Social & Export", isAction = true, badge = "NEW"),
    LabFeatureItem("f173_copy_artist", "173. Copy Artist Name Only", "Copies just the active artist name", "Social & Export", isAction = true, badge = "NEW"),
    LabFeatureItem("f174_copy_relnotes", "174. Copy v3.0 Changelog", "Copies SkyWave v3.0.0 highlight notes", "Social & Export", isAction = true, badge = "NEW"),
    LabFeatureItem("f175_copy_github", "175. Copy GitHub Repo URL", "Copies HariharasudhanRamesh/SkyWave URL", "Social & Export", isAction = true, badge = "NEW"),
    LabFeatureItem("f176_copy_supa", "176. Copy Supabase Endpoint", "Copies cloud release API endpoint URL", "Social & Export", isAction = true, badge = "NEW"),
    LabFeatureItem("f177_copy_devcard", "177. Copy Device Summary", "Copies OS, model, network & APK cert info", "Social & Export", isAction = true, badge = "NEW"),
    LabFeatureItem("f178_share_song", "178. Share Playing Song", "Opens Android Share Sheet with active track", "Social & Export", isAction = true, badge = "NEW"),
    LabFeatureItem("f179_read_clip", "179. Inspect Clipboard Text", "Previews clipboard length & link type", "Social & Export", isAction = true, badge = "NEW"),
    LabFeatureItem("f180_export_lab", "180. Copy Glass Lab Summary", "Copies active toggle count of all 210 features", "Social & Export", isAction = true, badge = "NEW"),

    // 10. Quick App Jumps & Privacy (f181..f190)
    LabFeatureItem("f181_jump_feed", "181. Jump to Feed Tab", "Switches straight to live Home Feed", "Navigation & Privacy", isAction = true, badge = "NEW"),
    LabFeatureItem("f182_jump_stats", "182. Jump to Stats Tab", "Opens listening stats & Wrapped deck", "Navigation & Privacy", isAction = true, badge = "NEW"),
    LabFeatureItem("f183_jump_search", "183. Jump to Search Tab", "Opens 9-tab live YouTube & JioSaavn search", "Navigation & Privacy", isAction = true, badge = "NEW"),
    LabFeatureItem("f184_jump_library", "184. Jump to Library Tab", "Opens playlists, favorites & downloads", "Navigation & Privacy", isAction = true, badge = "NEW"),
    LabFeatureItem("f185_tog_localpriv", "185. Toggle Local-Only Mode", "Limits optional telemetry & external pings", "Navigation & Privacy", isAction = true, badge = "NEW"),
    LabFeatureItem("f186_tog_diaglog", "186. Toggle Diagnostic Logs", "Enables or pauses stream trace logging", "Navigation & Privacy", isAction = true, badge = "NEW"),
    LabFeatureItem("f187_tog_wavynotif", "187. Toggle Wavy Notification", "Switches wavy scrubber style in media card", "Navigation & Privacy", isAction = true, badge = "NEW"),
    LabFeatureItem("f188_tog_headset", "188. Toggle Headset Pause", "Auto-pauses when headphones disconnect", "Navigation & Privacy", isAction = true, badge = "NEW"),
    LabFeatureItem("f189_tog_radio", "189. Toggle Infinite Radio", "Auto-refills queue with related tracks", "Navigation & Privacy", isAction = true, badge = "NEW"),
    LabFeatureItem("f190_tog_precache", "190. Toggle Aggressive Cache", "Keeps upcoming audio pre-buffered smoothly", "Navigation & Privacy", isAction = true, badge = "NEW")
)

val SKYWAVE_ANDROID_OS_20_FEATURES: List<LabFeatureItem> = listOf(
    LabFeatureItem("a01_dyn_shortcuts", "OS 1. Register App Shortcuts", "Refreshes long-press launcher Search/Library icons", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a02_pin_widget", "OS 2. Pin Music Widget", "Pins SkyWave Liquid Glass widget to Home Screen", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a03_internet_panel", "OS 3. Floating Internet Panel", "Android 10+ quick Wi-Fi & Mobile Data sheet", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a04_volume_panel", "OS 4. Floating Volume Panel", "Opens system media/ring/alarm volume slider", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a05_bluetooth", "OS 5. Bluetooth Audio Devices", "Pair & switch TWS earbuds or car stereo", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a06_sound_settings", "OS 6. Sound & Vibration", "Opens system Dolby/volume/vibration settings", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a07_display_settings", "OS 7. Display & Brightness", "Adjust refresh rate, brightness & dark mode", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a08_system_eq", "OS 8. System Audio Effects", "Opens Android hardware DSP control panel", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a09_app_details", "OS 9. App Info & Permissions", "Inspect mic, notification & install permissions", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a10_default_links", "OS 10. Open By Default Links", "Manage skywave:// deep link verification", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a11_accessibility", "OS 11. Accessibility Settings", "System font scale, mono audio & captions", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a12_battery_check", "OS 12. Battery Status Check", "Checks if SkyWave is Unrestricted for background", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a13_battery_opts", "OS 13. Battery Optimization", "Opens OEM Unrestricted battery allowlist", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a14_notif_channels", "OS 14. Notification Channels", "Configure playback, download & update alerts", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a15_app_language", "OS 15. Per-App Language", "Android 13+ native system app locale picker", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a16_storage_mgr", "OS 16. Device Storage Manager", "Inspect free phone storage for offline tracks", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a17_date_time", "OS 17. Date & Clock Sync", "Ensures accurate HTTPS & synced lyrics clock", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a18_keep_awake", "OS 18. Keep Screen On Now", "Sets FLAG_KEEP_SCREEN_ON on active window", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a19_haptic_test", "OS 19. VibratorManager Pulse", "Fires crisp hardware haptic motor pulse", "Android OS (20)", isAction = true, badge = "OS"),
    LabFeatureItem("a20_quick_tile", "OS 20. Quick Settings Tile", "Shows how to add SkyWave Play/Pause QS Tile", "Android OS (20)", isAction = true, badge = "OS")
)
