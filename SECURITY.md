# Security Policy

## Supported Versions

**Only the latest signed release** (`v4.5.5` BestPartAnalyzer Crash Fix Edition, `versionCode 455`, R8-optimized APK with short-track `coerceIn` crash fix, live-verified `ANDROID`/`IOS`/`ANDROID_VR` client rotation, mid-file HTTP 403 probe, leak-free `HeaderRegistry`, cross-host fallback, exact root-cause diagnostics, Voice AI + Auto Language, Resume-on-Reopen & Auto Supabase Cloud Backup built with permanent keystore `my-upload-key.jks`, SHA-256: `ba1b6f3554f7599e5acebf1d72f3449a9b77b426df792d6de6b94cab4a812b7e`) is supported and available for download. All older versions have been retired and removed from GitHub Releases and Supabase.

| Version | Supported | Download | Notes |
| ------- | --------- | -------- | ----- |
| `4.5.5` (2027 Latest) | :white_check_mark: | [SkyWave.apk](https://github.com/HariharasudhanRamesh/SkyWave/releases/download/v4.5.5/SkyWave.apk) | Only supported & downloadable version |
| `< 4.5.5` (All older versions) | :x: | Removed | Unsupported • No longer downloadable • Upgrade to `4.5.5` |

## Security Architecture & Hardening

SkyWave is built with defense-in-depth defaults for Android:

- **Permanent Release Signing & CI Verification Gate**: Every release APK is signed with `my-upload-key.jks` stored encrypted in GitHub Actions Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`). `.github/workflows/release.yml` runs `apksigner verify --print-certs` and aborts on any SHA-256 mismatch to prevent tampering or package conflicts.
- **Verified In-App APK Updates**: `UpdateDialog.kt` downloads APKs strictly inside app-private cache (`cacheDir/updates/`), validates `Content-Length` integrity, checks `canRequestPackageInstalls()` on Android 8+, installs via `FileProvider`, strips raw markdown from release notes, and deletes old/partial APKs automatically.
- **HTTPS-Only Transport (Strict SSL)**: `android:usesCleartextTraffic="false"` and an explicit `network_security_config.xml` block cleartext HTTP across all domains (`supabase.co`, `github.com`, `githubusercontent.com`, `lrclib.net`, `api.audd.io`, `jiosaavn.com`, `saavncdn.com`, `youtube.com`, `googlevideo.com`, `googleapis.com`) and restrict trust anchors to system CAs.
- **Supabase Row-Level Security (RLS) & Token Encryption**: Cloud sync (`public.skywave_cloud_backups` with strict `(select auth.uid()) = user_id` RLS & zero anonymous access), releases, and Email/Password auth use Supabase's public publishable key (`sb_publishable_...`) with server-side RLS enforced on every user table (including `v4.3.0` fix for the `playlist_activity` collaborator policy tautology, `24` optimized `(select auth.uid())` policies, and `25` FK covering indexes). Access & refresh tokens are encrypted at rest with **Android Keystore AES-256-GCM** (`SecureTokenStorage.kt`) and refresh automatically when expired. Service role keys and secrets are **never** bundled in the APK or repository.
- **Backup & Data Extraction Exclusions**: `data_extraction_rules.xml` and `backup_rules.xml` exclude DataStore preferences (including auth session tokens) and SharedPreferences from Android Auto Backup and device-to-device transfers.
- **Cookie-Free Backup & Safe Imports**: Local JSON/M3U8/CSV backup and restore enforces a strict 16 MB streaming read cap to prevent memory exhaustion / DoS from malformed files.
- **Secret Hygiene**: `.env`, `.env.keystore`, keystores (`*.jks`, `*.keystore`), `local.properties`, and `*.apk` are excluded via `.gitignore`.
- **Zero-Permission Local Storage**: Local audio scanning uses Android Storage Access Framework (SAF) instead of broad storage permissions.

## Reporting a Vulnerability

If you discover a security vulnerability in SkyWave, please **do not** open a public issue with exploit details.

Instead, report it privately via GitHub Security Advisories:
- Go to **Security** → **Report a vulnerability** on the [SkyWave repository](https://github.com/HariharasudhanRamesh/SkyWave/security/advisories).

We aim to acknowledge reports within **48 hours** and provide a fix or mitigation plan as quickly as possible.
