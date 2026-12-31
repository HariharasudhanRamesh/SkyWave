# Security Policy

## Supported Versions

| Version | Supported          |
| ------- | ------------------ |
| 1.0.x   | :white_check_mark: |

## Security Architecture & Hardening

SkyWave is built with defense-in-depth defaults for Android:

- **HTTPS-Only Transport**: `android:usesCleartextTraffic="false"` and an explicit `network_security_config.xml` block cleartext HTTP across all domains and restrict trust anchors to system CAs.
- **Supabase Row-Level Security (RLS)**: Cloud sync uses Supabase's public publishable key (`sb_publishable_...`) with server-side RLS enforced on every user table (`favorites`, `playlists`, `user_settings`, `profiles`, etc.). Service role keys and secrets are **never** bundled in the APK or repository.
- **Backup & Data Extraction Exclusions**: `data_extraction_rules.xml` and `backup_rules.xml` exclude DataStore preferences and SharedPreferences from Android Auto Backup and device-to-device transfers.
- **Cookie-Free Backup & Safe Imports**: Local JSON/M3U8/CSV backup and restore enforces a strict 16 MB streaming read cap to prevent memory exhaustion / DoS from malformed files.
- **Secret Hygiene**: `.env`, keystores (`*.jks`, `debug.keystore`), and `local.properties` are excluded via `.gitignore`.
- **Zero-Permission Local Storage**: Local audio scanning uses Android Storage Access Framework (SAF) instead of broad storage permissions.

## Reporting a Vulnerability

If you discover a security vulnerability in SkyWave, please **do not** open a public issue with exploit details.

Instead, report it privately via GitHub Security Advisories:
- Go to **Security** → **Report a vulnerability** on the [SkyWave repository](https://github.com/HariharasudhanRamesh/SkyWave/security/advisories).

We aim to acknowledge reports within **48 hours** and provide a fix or mitigation plan as quickly as possible.
