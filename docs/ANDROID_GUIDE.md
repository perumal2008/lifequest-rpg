# LIFEQUEST RPG — Android APK & AAB Guide (Capacitor)

## App Identity
- **App Name**: `LIFEQUEST RPG`
- **Package ID**: `com.perumal.lifequest`
- **Web Build Directory**: `frontend/dist`
- **Android Native Project**: `frontend/android`

## Prerequisites & Step-by-Step Build Instructions

1. **Install Node.js**: Install Node.js 20 LTS or newer (`node -v`, `npm -v`).
2. **Install Android Studio**: Download and install Android Studio (Ladybug or newer) from developer.android.com.
3. **Install Android SDK**: Inside Android Studio -> SDK Manager, install **Android 14 / 15 SDK Platform (API 34/35)**, **Android SDK Build-Tools**, and **Android SDK Platform-Tools**, and set `ANDROID_HOME` (typically `C:\Users\<user>\AppData\Local\Android\Sdk`).
4. **Install Capacitor Packages**: Already configured in `frontend/package.json` (`@capacitor/core`, `@capacitor/cli`, `@capacitor/android`, `@capacitor/app`, `@capacitor/network`, `@capacitor/local-notifications`, `@capacitor/status-bar`, `@capacitor/splash-screen`, `@capacitor/preferences`). Run `npm install` inside `frontend/`.
5. **Create / Verify Android Project**: `npx cap add android` (already generated in `frontend/android`).
6. **Build & Synchronize Web Assets**:
   Configure `frontend/.env.production` with `VITE_API_BASE_URL=https://<your-render-backend>.onrender.com/api` (never store database URIs or AI keys in `.env.production` or the APK!).
   ```powershell
   cd frontend
   npm run build
   npx cap sync android
   ```
7. **Open the Android Project**:
   ```powershell
   npx cap open android
   ```
8. **Build a Debug APK**:
   In Android Studio: **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**, or via Gradle:
   ```powershell
   cd frontend\android
   .\gradlew.bat assembleDebug
   ```
   Output: `frontend/android/app/build/outputs/apk/debug/app-debug.apk`
9. **Build a Signed Release APK**:
   Create an upload keystore (never commit `.keystore`/`.jks` to GitHub!):
   ```powershell
   keytool -genkey -v -keystore lifequest-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias lifequest
   ```
   In Android Studio: **Build -> Generate Signed Bundle / APK -> APK -> select keystore -> release** (or configure `signingConfigs` in `app/build.gradle` via env vars and run `.\gradlew.bat assembleRelease`).
10. **Generate an AAB for Google Play Store**:
    In Android Studio: **Build -> Generate Signed Bundle / APK -> Android App Bundle** (or `.\gradlew.bat bundleRelease`). Output: `app/build/outputs/bundle/release/app-release.aab`.

## Offline & Sync Behavior on Android
- Read snapshots are cached in local preferences so previously loaded stats/missions remain readable offline.
- Offline banner clearly states **"Offline Mode — Viewing cached snapshot. Server sync pending."**
- Queued completions (`clientSyncId` UUID) wait until network connectivity returns and submit to the Spring Boot backend, which validates eligibility and blocks duplicate XP grants.
