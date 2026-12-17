# LIFEQUEST RPG — Deployment & Free-Tier Strategy Guide

## Architecture Mapping
- **Source Control**: GitHub (with CI workflow at `.github/workflows/ci.yml`)
- **Database**: MongoDB Atlas (`M0` Free Tier — 512 MB storage)
- **Backend**: Render Free Web Service (Dockerized Spring Boot `backend/Dockerfile` tuned to `-Xmx320m` for 512 MB RAM containers; root Blueprint `render.yaml`)
- **Frontend**: Vercel Hobby Free Tier (`frontend/vercel.json` with SPA rewrites & HTTP security headers)
- **Android**: Built locally via Android Studio / Gradle connecting to the Render HTTPS API

---

## Step-by-Step Deployment Checklist

### 1. Run Local Preflight & Generate Production `JWT_SECRET`
```powershell
.\scripts\verify-deploy-readiness.ps1 -GenerateJwtSecret
```
Copy the generated `JWT_SECRET` into your password manager / Render Dashboard (never commit it).

### 2. Push Source Code to GitHub
Create an empty repository on GitHub (e.g., `lifequest-rpg`), then run:
```powershell
git remote add origin https://github.com/<your-username>/lifequest-rpg.git
git push -u origin main
```

### 3. Create MongoDB Atlas Database (`M0` Free Cluster)
1. Sign in to MongoDB Atlas and create a free **M0** shared cluster.
2. In **Database Access**, create a database user with a strong generated password (Read and write to any database, or scoped to `lifequest_rpg`).
3. In **Network Access**, allow Render's outbound IPs (or `0.0.0.0/0` protected by TLS + strong user credentials).
4. Copy the driver connection string and insert your DB name:
   ```text
   mongodb+srv://<db-user>:<db-password>@<cluster-host>/lifequest_rpg?retryWrites=true&w=majority
   ```

### 4. Deploy Spring Boot Backend on Render
1. In Render Dashboard: **New -> Blueprint** (uses root `render.yaml`) or **New -> Web Service** with:
   - **Root Directory**: `backend`
   - **Runtime**: `Docker`
   - **Instance Type**: `Free`
   - **Health Check Path**: `/api/health`
2. Set required Environment Variables in Render:
   - `SPRING_PROFILES_ACTIVE=prod`
   - `MONGODB_URI=<your-atlas-connection-string>`
   - `JWT_SECRET=<generated-64+-char-secret>`
   - `APP_CORS_ALLOWED_ORIGINS=https://<your-vercel-app>.vercel.app,capacitor://localhost,https://localhost,http://localhost,http://localhost:5173`
   - `AI_PROVIDER=rule-based` (or `gemini` / `openai-compatible`)
   - `AI_API_KEY=<optional-llm-key-stored-only-on-render>`
   - `AI_MODEL=gemini-2.0-flash`
3. Wait for build & check `https://<your-render-service>.onrender.com/api/health` returns `"database": "UP"`.

### 5. Deploy React Frontend on Vercel
1. Import your GitHub repository in Vercel.
2. Configure **Root Directory**: `frontend`
   - **Framework Preset**: `Vite`
   - **Build Command**: `npm run build`
   - **Output Directory**: `dist`
3. Add Environment Variable in Vercel:
   - `VITE_API_BASE_URL=https://<your-render-service>.onrender.com/api`
4. Deploy, copy your live `https://<your-vercel-app>.vercel.app` domain, and verify `APP_CORS_ALLOWED_ORIGINS` on Render includes that exact URL (with no trailing slash).

### 6. Test Live Production Stack & Build Synchronized Android APK
1. Open your Vercel URL, register a real account, complete onboarding, create & complete a mission, refresh the browser, and verify persistence in MongoDB Atlas.
2. Build your Android APK pointing to the exact same Render backend:
   ```powershell
   .\frontend\scripts\build-android.ps1 -Mode release-apk -ApiBaseUrl "https://<your-render-service>.onrender.com/api"
   ```
3. Sign in with the same account on Android and verify profile, XP, quests, and AI Game Master history synchronize identically.

---

## Free-Tier Limitations & Honesty Notice
- **Render Free Web Service**: Spins down after ~15 minutes of inactivity; cold starts typically take 30–60 seconds on the first request. Monthly free runtime hours are capped and 24/7 uptime is not SLA-guaranteed.
- **MongoDB Atlas M0**: 512 MB storage limit and shared RAM/connections.
- **AI Free Tiers**: External LLM APIs impose strict RPM/TPM rate limits; LIFEQUEST automatically falls back to `RuleBasedAiProvider` when keys are omitted or quotas are exceeded so all core RPG gameplay works uninterrupted.
- **Vercel Hobby**: Non-commercial usage limits and monthly bandwidth caps apply.
- No permanent free 24/7 uptime is guaranteed by third-party free tiers.
