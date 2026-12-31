# SkyWave Permanent Release Rules & In-Place Update Workflow

This document defines the **mandatory, permanent release pipeline** for **SkyWave** (`HariharasudhanRamesh/SkyWave`). Every future release (`vX.Y.Z`) must follow these exact rules so users always update **directly in-place** without uninstalling or losing logins, playlists, or settings.

---

## 1. Immutable Identity & Signing Rules

| Rule | Locked Value | Never Change |
|---|---|---|
| **GitHub Repository** | `HariharasudhanRamesh/SkyWave` | Always publish here |
| **`applicationId`** | `com.aistudio.skywave.mkrxqz` | Changing breaks in-place updates |
| **Permanent Keystore** | `my-upload-key.jks` (alias: `upload`, valid until 2054) | Never regenerate or use `debug.keystore` |
| **SHA-256 Certificate Digest** | `ba1b6f3554f7599e5acebf1d72f3449a9b77b426df792d6de6b94cab4a812b7e` | Verified automatically before every publish |
| **Direct Latest APK URL** | `https://github.com/HariharasudhanRamesh/SkyWave/releases/latest/download/SkyWave.apk` | Asset name must always be `SkyWave.apk` |
| **Supabase Project** | `ocksvrocgkmncsvfqgwg` (`public.app_releases`, `flavor = 'vivoOrigin'`) | Always retire older `is_latest` rows first |
| **Website URL** | `https://skywave-app.vercel.app` | Auto-reads `public.app_releases` |

### Required GitHub Actions Secrets
- `KEYSTORE_BASE64` — Base64-encoded `my-upload-key.jks`
- `KEYSTORE_PASSWORD` — Keystore password
- `KEY_ALIAS` — `upload`
- `KEY_PASSWORD` — Key password
- *(Optional)* `SUPABASE_SERVICE_ROLE_KEY` — Enables automatic Supabase `app_releases` updates directly from `.github/workflows/release.yml` (never commit this key to git or APK).

### Strict Versioning Rule
- Every new release must **strictly increment `versionCode`** (`+1` or higher) and update `versionName` in `app/build.gradle.kts`.
- Never reuse or downgrade a `versionCode`.
- Current baseline: `versionName = "1.7.0"`, `versionCode = 170`.

---

## 2. Signature Verification Gate (Mandatory)

Before any APK is uploaded to GitHub Releases or announced to users, verify the certificate with `apksigner`:

```bash
apksigner verify --print-certs SkyWave.apk
```

Expected SHA-256 digest (must match **character-for-character**):

```text
ba1b6f3554f7599e5acebf1d72f3449a9b77b426df792d6de6b94cab4a812b7e
```

If the digest does **not** match, **ABORT immediately** — publishing a mismatched signature causes Android's *"App not installed as package conflicts with an existing package"* error.

---

## 3. Automated GitHub Release Publishing

Use `.github/workflows/release.yml`:
- Triggered automatically on pushing a `v*` tag (e.g., `v1.7.1`) or manually via **Actions → SkyWave Production Release → Run workflow**.
- Enforces:
  1. `KEYSTORE_BASE64` exists (refuses to generate ephemeral/debug keys).
  2. `applicationId` equals `com.aistudio.skywave.mkrxqz`.
  3. Builds signed `app/build/outputs/apk/release/app-release.apk` → `SkyWave.apk`.
  4. Verifies SHA-256 fingerprint via `apksigner verify --print-certs`.
  5. Publishes the GitHub Release tagged `vX.Y.Z` with `SkyWave.apk` (`make_latest: true`).
  6. Always removes decoded `my-upload-key.jks` at job end.

For local Windows builds, run:

```powershell
.\scripts\release.ps1 -VersionName "1.7.1" -VersionCode 171 -Notes "Plain-text line 1`nPlain-text line 2"
```

---

## 4. Supabase `public.app_releases` Update Rule

Every release must update `public.app_releases` so existing users receive the **In-App Update Popup** immediately:

1. Mark all older rows for `flavor = 'vivoOrigin'` as `is_latest = false`.
2. Insert the new row with:
   - `version_name`: `'SkyWave-X.Y.Z'`
   - `version_code`: integer matching `app/build.gradle.kts`
   - `flavor`: `'vivoOrigin'`
   - `apk_url` & `download_url`: `'https://github.com/HariharasudhanRamesh/SkyWave/releases/latest/download/SkyWave.apk'`
   - `release_notes`: **plain text only** (use `- ` bullets and newlines; **no raw markdown** like `###`, `**`, or backticks so the in-app popup renders cleanly)
   - `is_latest`: `true`

```sql
UPDATE public.app_releases
SET is_latest = false
WHERE flavor = 'vivoOrigin' AND is_latest = true;

INSERT INTO public.app_releases (
  version_name,
  version_code,
  flavor,
  apk_url,
  download_url,
  release_notes,
  is_latest,
  created_at,
  published_at
)
VALUES (
  'SkyWave-X.Y.Z',
  171,
  'vivoOrigin',
  'https://github.com/HariharasudhanRamesh/SkyWave/releases/latest/download/SkyWave.apk',
  'https://github.com/HariharasudhanRamesh/SkyWave/releases/latest/download/SkyWave.apk',
  E'- Short plain-text summary of improvement 1\n- Short plain-text summary of fix 2',
  true,
  NOW(),
  NOW()
);
```

### In-App Updater Contract
- `UpdateDialog.kt` must always:
  - Download the direct `.apk` URL **inside the app** to `cacheDir/updates/SkyWave-update.apk`.
  - Verify `Content-Length` / file integrity and clean up old/partial APKs.
  - Check `canRequestPackageInstalls()` on Android 8+ and launch the Android installer via `FileProvider` (`application/vnd.android.package-archive`) — **never redirect to GitHub or an external browser**.

---

## 5. README, GitHub About & Website Sync Checklist

On every release `vX.Y.Z`:
- [ ] Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
- [ ] Build signed `assembleRelease` APK and pass `apksigner` SHA-256 check.
- [ ] Publish GitHub Release `vX.Y.Z` with `SkyWave.apk` (`--latest`).
- [ ] Update `public.app_releases` in Supabase (`is_latest = false` on old rows, insert new row with plain-text `release_notes`).
- [ ] Update `README.md` download link label and changelog summary.
- [ ] Update GitHub repository **About** description (`gh repo edit HariharasudhanRamesh/SkyWave --description "..." --homepage "https://skywave-app.vercel.app"`).
- [ ] Verify `https://skywave-app.vercel.app` displays the new version from Supabase.

When you ask **"Release new version vX.Y.Z"**, this entire checklist runs automatically end-to-end.
