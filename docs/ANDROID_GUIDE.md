# LIFEQUEST RPG — Android APK & AAB Guide (Capacitor)

## App Identity
- **App Name**: `LIFEQUEST RPG`
- **Package ID**: `com.perumal.lifequest`
- **Web Build Directory**: `frontend/dist`
- **Android Native Project**: `frontend/android`
- **Build Helper Script**: `frontend/scripts/build-android.ps1`

## Prerequisites & Step-by-Step Build Instructions

1. **Install Node.js**: Install Node.js 20 LTS or newer (`node -v`, `npm -v`) and JDK 17 (`keytool` and `java`).
2. **Install Android Studio** (Windows PowerShell):
   ```powershell
   winget install --id Google.AndroidStudio --exact --source winget
   ```
   Or download Android Studio from https://developer.android.com/studio.
3. **Install Android SDK**:
   Launch Android Studio once -> **SDK Manager** -> install **Android 14 (API 34) SDK Platform**, **Android SDK Build-Tools**, and **Android SDK Platform-Tools**.
   Set `ANDROID_HOME` (default: `C:\Users\<username>\AppData\Local\Android\Sdk`).
4. **Install Capacitor Packages**: Already configured in `frontend/package.json` (`@capacitor/core`, `@capacitor/cli`, `@capacitor/android`, `@capacitor/app`, `@capacitor/network`, `@capacitor/local-notifications`, `@capacitor/status-bar`, `@capacitor/splash-screen`, `@capacitor/preferences`).
5. **Android Native Project & Hardening (Already Configured)**:
   - `frontend/android` generated via `npx cap add android`
   - `network_security_config.xml` enforces HTTPS for remote backends while permitting `http://10.0.2.2` only for local Android Emulator testing
   - Custom obsidian/gold launcher crest (`ic_launcher_foreground.xml`) & notification icon (`ic_stat_lifequest.xml`)
   - `POST_NOTIFICATIONS`, `INTERNET`, and `ACCESS_NETWORK_STATE` permissions configured in `AndroidManifest.xml`
6. **Build & Synchronize Web Assets**:
   Create `frontend/.env.production` (gitignored) with your HTTPS Render API URL (or `http://10.0.2.2:8080/api` for local Android Emulator testing; **never** store database URIs or AI keys in `.env.production` or the APK!):
   ```powershell
   cd frontend
   npm run build
   npx cap sync android
   ```
7. **Open the Android Project in Android Studio**:
   ```powershell
   npx cap open android
   ```
8. **Build a Debug APK** (GUI or Helper Script):
   - **Automated Script**:
     ```powershell
     .\frontend\scripts\build-android.ps1 -Mode debug -ApiBaseUrl "http://10.0.2.2:8080/api"
     ```
   - **Or via Gradle**:
     ```powershell
     cd frontend\android
     .\gradlew.bat assembleDebug
     ```
   Output: `frontend/android/app/build/outputs/apk/debug/app-debug.apk`
   Install on emulator/USB device: `adb install -r frontend\android\app\build\outputs\apk\debug\app-debug.apk`.
9. **Build a Signed Release APK**:
   Generate a private upload keystore using JDK 17 `keytool` (never commit `.keystore`/`.jks` to GitHub!):
   ```powershell
   keytool -genkey -v -keystore lifequest-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias lifequest
   ```
   Set environment variables and run:
   ```powershell
   $env:LIFEQUEST_KEYSTORE_PATH="C:\secure-keys\lifequest-release.jks"
   $env:LIFEQUEST_KEYSTORE_PASSWORD="<keystore-password>"
   $env:LIFEQUEST_KEY_ALIAS="lifequest"
   $env:LIFEQUEST_KEY_PASSWORD="<key-password>"
   .\frontend\scripts\build-android.ps1 -Mode release-apk -ApiBaseUrl "https://<your-render-backend>.onrender.com/api"
   ```
   Output: `frontend/android/app/build/outputs/apk/release/app-release.apk`
10. **Generate a Signed Play Store AAB**:
    ```powershell
    .\frontend\scripts\build-android.ps1 -Mode release-aab -ApiBaseUrl "https://<your-render-backend>.onrender.com/api"
    ```
    Output: `frontend/android/app/build/outputs/bundle/release/app-release.aab`

## Offline & Sync Behavior on Android
- Read snapshots are cached in local preferences so previously loaded stats/missions remain readable offline.
- Offline banner clearly states **"Offline Mode active — displaying previously cached RPG snapshot."**
- Queued completions (`clientSyncId` UUID) wait until network connectivity returns and submit to the Spring Boot backend, which validates eligibility and prevents duplicate XP grants via `user_sync_partial_unique`.
