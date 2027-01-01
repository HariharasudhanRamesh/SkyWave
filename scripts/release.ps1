param(
    [Parameter(Mandatory = $true)][string]$VersionName,
    [Parameter(Mandatory = $true)][int]$VersionCode,
    [Parameter(Mandatory = $true)][string]$Notes
)

$ErrorActionPreference = "Stop"
$Repo = "HariharasudhanRamesh/SkyWave"
$ExpectedAppId = "com.aistudio.skywave.mkrxqz"
$ExpectedSha256 = "ba1b6f3554f7599e5acebf1d72f3449a9b77b426df792d6de6b94cab4a812b7e"
$Tag = if ($VersionName.StartsWith("v")) { $VersionName } else { "v$VersionName" }
$CleanVer = $VersionName.TrimStart("v", "V")
$ApkUrl = "https://github.com/$Repo/releases/download/$Tag/SkyWave.apk"

# 1. Safety checks on applicationId & versionCode
$GradleText = Get-Content "app\build.gradle.kts" -Raw
if ($GradleText -notmatch "applicationId\s*=\s*`"$ExpectedAppId`"") {
    throw "ERROR: applicationId mismatch! Expected $ExpectedAppId."
}
if ($GradleText -match "versionCode\s*=\s*(\d+)") {
    $PrevCode = [int]$Matches[1]
    if ($VersionCode -le $PrevCode) {
        throw "ERROR: New versionCode ($VersionCode) must be strictly greater than current ($PrevCode)."
    }
}

# 2. Bump versionCode and versionName
$UpdatedGradle = $GradleText `
    -replace "versionCode\s*=\s*\d+", "versionCode = $VersionCode" `
    -replace 'versionName\s*=\s*"[^"]+"', "versionName = `"$CleanVer`""
Set-Content "app\build.gradle.kts" $UpdatedGradle -NoNewline
Write-Host "Updated app/build.gradle.kts -> versionName=$CleanVer, versionCode=$VersionCode" -ForegroundColor Cyan

# 3. Load permanent keystore credentials (gitignored .env.keystore)
if (-not (Test-Path ".env.keystore") -or -not (Test-Path "my-upload-key.jks")) {
    throw "ERROR: Permanent keystore (my-upload-key.jks) or .env.keystore is missing."
}
Get-Content ".env.keystore" | ForEach-Object {
    $parts = $_ -split "=", 2
    if ($parts.Count -eq 2) {
        [Environment]::SetEnvironmentVariable($parts[0].Trim(), $parts[1].Trim(), "Process")
    }
}
$env:KEYSTORE_PATH = (Resolve-Path "my-upload-key.jks").Path
$env:KEYSTORE_PASSWORD = $env:STORE_PASSWORD

# 4. Build signed release APK
& "C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot\bin\java.exe" -Xmx64m -Xms64m "-Dorg.gradle.appname=gradlew" -classpath "gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain assembleRelease --no-daemon
if ($LASTEXITCODE -ne 0) { throw "assembleRelease failed." }
Copy-Item "app\build\outputs\apk\release\app-release.apk" "SkyWave.apk" -Force

# 5. Mandatory apksigner SHA-256 + aapt2 version verification gate
$Apksigner = Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\build-tools" -Recurse -Filter "apksigner.bat" |
    Sort-Object FullName -Descending | Select-Object -First 1 -ExpandProperty FullName
if (-not $Apksigner) { throw "ERROR: apksigner.bat not found." }
$prevEap = $ErrorActionPreference
$ErrorActionPreference = "Continue"
$CertOut = (& $Apksigner verify --print-certs "SkyWave.apk" 2>&1) | Out-String
$ErrorActionPreference = $prevEap
if ($LASTEXITCODE -ne 0 -or $CertOut -notmatch $ExpectedSha256) {
    Write-Host $CertOut
    throw "ERROR: APK signature SHA-256 does NOT match permanent keystore ($ExpectedSha256)!"
}
$Aapt2 = Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\build-tools" -Recurse -Filter "aapt2.exe" |
    Sort-Object FullName -Descending | Select-Object -First 1 -ExpandProperty FullName
if ($Aapt2) {
    $Badging = (& $Aapt2 dump badging "SkyWave.apk" 2>&1 | Select-Object -First 2) | Out-String
    if ($Badging -notmatch "versionCode='$VersionCode'" -or $Badging -notmatch "versionName='$CleanVer'") {
        Write-Host $Badging
        throw "ERROR: Built APK version mismatch! Expected versionCode=$VersionCode, versionName=$CleanVer."
    }
    Write-Host "APK version verified: $CleanVer (build $VersionCode)" -ForegroundColor Green
}
Write-Host "Signature verified: $ExpectedSha256" -ForegroundColor Green

# 6. Publish GitHub Release targeting main (prevents tag pointing at stale commit)
gh release create $Tag "SkyWave.apk" --repo $Repo --target main --title "SkyWave $Tag" --notes $Notes --latest
if ($LASTEXITCODE -ne 0) { throw "gh release create failed." }

# 6b. Remove older releases so only the latest version remains supported and downloadable
$ExistingTags = gh release list --repo $Repo --limit 50 --json tagName --jq '.[].tagName'
foreach ($oldTag in $ExistingTags) {
    if ($oldTag -and $oldTag -ne $Tag) {
        gh release delete $oldTag --repo $Repo --yes --cleanup-tag
        Write-Host "Retired old release: $oldTag" -ForegroundColor DarkGray
    }
}

# 7. Output ready-to-run Supabase SQL (plain-text release_notes)
$EscapedNotes = $Notes.Replace("'", "''")
Write-Host "`n--- SUPABASE app_releases SQL ---" -ForegroundColor Yellow
Write-Host @"
UPDATE public.app_releases
SET is_latest = false
WHERE flavor = 'vivoOrigin' AND is_latest = true;

INSERT INTO public.app_releases (
  version_name, version_code, flavor, apk_url, download_url, release_notes, is_latest, created_at, published_at
) VALUES (
  'SkyWave-$CleanVer', $VersionCode, 'vivoOrigin', '$ApkUrl', '$ApkUrl',
  '$EscapedNotes', true, NOW(), NOW()
);
"@
