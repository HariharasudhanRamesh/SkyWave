# Security Policy

## Supported Versions

Only signed production releases built with the permanent SkyWave release keystore (`my-upload-key.jks`, SHA-256: `ba1b6f3554f7599e5acebf1d72f3449a9b77b426df792d6de6b94cab4a812b7e`) receive updates and support:

| Version | Supported | Signing Key | Notes |
| ------- | --------- | ----------- | ----- |
| `1.7.6` (Latest) | :white_check_mark: | Permanent Release Keystore | Recommended • In-place updates enabled |
| `1.7.0` – `1.7.5` | :white_check_mark: | Permanent Release Keystore | Upgrade in-place to `1.7.6` via in-app popup |
| `1.6.1` – `1.6.2` | :white_check_mark: | Permanent Release Keystore | Upgrade in-place to `1.7.6` via in-app popup |
| `1.0.0` – `1.6.0` | :x: | Legacy Debug Keystore | End-of-life • Uninstall once & install `1.7.6` |

## Security Architecture & Hardening

SkyWave is built with defense-in-depth defaults for Android:

- **Permanent Release Signing & CI Verification Gate**: Every release APK is signed with `my-upload-key.jks` stored encrypted in GitHub Actions Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`). `.github/workflows/release.yml` runs `apksigner verify --print-certs` and aborts on any SHA-256 mismatch to prevent tampering or package conflicts.
- **Verified In-App APK Updates**: `UpdateDialog.kt` downloads APKs strictly inside app-private cache (`cacheDir/updates/`), validates `Content-Length` integrity, checks `canRequestPackageInstalls()` on Android 8+, installs via `FileProvider`, strips raw markdown from release notes, and deletes old/partial APKs automatically.
- **HTTPS-Only Transport**: `android:usesCleartextTraffic="false"` and an explicit `network_security_config.xml` block cleartext HTTP across all domains and restrict trust anchors to system CAs.
- **Supabase Row-Level Security (RLS)**: Cloud sync, releases, and Email/Password auth use Supabase's public publishable key (`sb_publishable_...`) with server-side RLS enforced on every user table (`favorites`, `playlists`, `user_settings`, `profiles`, etc.). Service role keys and secrets are **never** bundled in the APK or repository.
- **Backup & Data Extraction Exclusions**: `data_extraction_rules.xml` and `backup_rules.xml` exclude DataStore preferences (including auth session tokens) and SharedPreferences from Android Auto Backup and device-to-device transfers.
- **Cookie-Free Backup & Safe Imports**: Local JSON/M3U8/CSV backup and restore enforces a strict 16 MB streaming read cap to prevent memory exhaustion / DoS from malformed files.
- **Secret Hygiene**: `.env`, `.env.keystore`, keystores (`*.jks`, `*.keystore`), `local.properties`, and `*.apk` are excluded via `.gitignore`.
- **Zero-Permission Local Storage**: Local audio scanning uses Android Storage Access Framework (SAF) instead of broad storage permissions.

## Reporting a Vulnerability

If you discover a security vulnerability in SkyWave, please **do not** open a public issue with exploit details.

Instead, report it privately via GitHub Security Advisories:
- Go to **Security** → **Report a vulnerability** on the [SkyWave repository](https://github.com/HariharasudhanRamesh/SkyWave/security/advisories).

We aim to acknowledge reports within **48 hours** and provide a fix or mitigation plan as quickly as possible.
