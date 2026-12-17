param(
    [ValidateSet("debug", "release-apk", "release-aab")]
    [string]$Mode = "debug",
    [string]$ApiBaseUrl = ""
)

$ErrorActionPreference = "Stop"
$FrontendDir = Split-Path -Parent $PSScriptRoot
$AndroidDir = Join-Path $FrontendDir "android"

# Ensure JAVA_HOME is configured
if (-not $env:JAVA_HOME) {
    $DefaultJdk = "C:\Users\perum\AppData\Local\Programs\Eclipse Adoptium\jdk-17.0.20.101-hotspot"
    if (Test-Path $DefaultJdk) {
        $env:JAVA_HOME = $DefaultJdk
    } else {
        throw "JAVA_HOME is not set. Please set JAVA_HOME to JDK 17."
    }
}

# Verify Android SDK location
$SdkPath = $env:ANDROID_HOME
if (-not $SdkPath) { $SdkPath = $env:ANDROID_SDK_ROOT }
if (-not $SdkPath -and (Test-Path "$env:LOCALAPPDATA\Android\Sdk")) {
    $SdkPath = "$env:LOCALAPPDATA\Android\Sdk"
    $env:ANDROID_HOME = $SdkPath
    $env:ANDROID_SDK_ROOT = $SdkPath
}

if (-not $SdkPath -or -not (Test-Path $SdkPath)) {
    Write-Host ""
    Write-Host "Android SDK not found on this machine." -ForegroundColor Red
    Write-Host "1. Install Android Studio: winget install --id Google.AndroidStudio --exact --source winget"
    Write-Host "2. Launch Android Studio once -> SDK Manager -> install Android 14 (API 34) SDK + Build-Tools + Platform-Tools."
    Write-Host "3. Re-run this script after SDK installation."
    exit 1
}

# Ensure local.properties points to SDK (gitignored)
Set-Content -Path (Join-Path $AndroidDir "local.properties") -Value ("sdk.dir=" + ($SdkPath -replace "\\", "\\")) -Encoding ASCII

if ($ApiBaseUrl) {
    $env:VITE_API_BASE_URL = $ApiBaseUrl
    Write-Host "Using VITE_API_BASE_URL=$ApiBaseUrl" -ForegroundColor Cyan
}

Push-Location $FrontendDir
try {
    Write-Host "Building web bundle and syncing Capacitor Android..." -ForegroundColor Cyan
    npm run build
    if ($LASTEXITCODE -ne 0) { throw "Vite build failed." }
    npx cap sync android
    if ($LASTEXITCODE -ne 0) { throw "Capacitor sync failed." }
} finally {
    Pop-Location
}

Push-Location $AndroidDir
try {
    switch ($Mode) {
        "debug" {
            Write-Host "Building Debug APK..." -ForegroundColor Yellow
            .\gradlew.bat assembleDebug
            if ($LASTEXITCODE -ne 0) { throw "Gradle assembleDebug failed." }
            Write-Host "Debug APK ready at: $AndroidDir\app\build\outputs\apk\debug\app-debug.apk" -ForegroundColor Green
        }
        "release-apk" {
            if (-not $env:LIFEQUEST_KEYSTORE_PATH) {
                throw "Set LIFEQUEST_KEYSTORE_PATH, LIFEQUEST_KEYSTORE_PASSWORD, LIFEQUEST_KEY_ALIAS, LIFEQUEST_KEY_PASSWORD before release signing."
            }
            Write-Host "Building Signed Release APK..." -ForegroundColor Yellow
            .\gradlew.bat assembleRelease
            if ($LASTEXITCODE -ne 0) { throw "Gradle assembleRelease failed." }
            Write-Host "Release APK ready at: $AndroidDir\app\build\outputs\apk\release\app-release.apk" -ForegroundColor Green
        }
        "release-aab" {
            if (-not $env:LIFEQUEST_KEYSTORE_PATH) {
                throw "Set LIFEQUEST_KEYSTORE_PATH, LIFEQUEST_KEYSTORE_PASSWORD, LIFEQUEST_KEY_ALIAS, LIFEQUEST_KEY_PASSWORD before AAB signing."
            }
            Write-Host "Building Signed Release AAB..." -ForegroundColor Yellow
            .\gradlew.bat bundleRelease
            if ($LASTEXITCODE -ne 0) { throw "Gradle bundleRelease failed." }
            Write-Host "Play Store AAB ready at: $AndroidDir\app\build\outputs\bundle\release\app-release.aab" -ForegroundColor Green
        }
    }
} finally {
    Pop-Location
}
