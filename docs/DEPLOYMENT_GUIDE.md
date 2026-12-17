# LIFEQUEST RPG — Deployment & Free-Tier Strategy Guide

## Architecture Mapping
- **Source Control**: GitHub
- **Database**: MongoDB Atlas (`M0` Free Tier — 512 MB storage)
- **Backend**: Render Free Web Service (Dockerized Spring Boot `backend/Dockerfile`)
- **Frontend**: Vercel Hobby Free Tier (`frontend/vercel.json`)
- **Android**: Built locally via Android Studio / Gradle connecting to the Render HTTPS API

## Step-by-Step Deployment Checklist

1. **Configure Project & Push to GitHub**: Ensure `.env` and `.jks` files are excluded by `.gitignore`.
2. **Create MongoDB Atlas Database (`M0`)**:
   - Create a free M0 cluster on MongoDB Atlas.
   - Create a database user with strong generated credentials.
   - Configure Network Access (allow Render outbound IPs or `0.0.0.0/0` with strong auth + TLS).
   - Copy the `mongodb+srv://...` connection string.
3. **Deploy Spring Boot Backend on Render**:
   - Connect GitHub repo, root directory `backend/`, environment `Docker` (uses `backend/Dockerfile` or `backend/render.yaml`).
   - Set environment variables in Render Dashboard:
     - `MONGODB_URI`
     - `JWT_SECRET` (random 64+ character secret)
     - `APP_CORS_ALLOWED_ORIGINS=https://<your-vercel-domain>.vercel.app,capacitor://localhost,https://localhost,http://localhost,http://localhost:5173`
     - `AI_PROVIDER` (`rule-based`, `gemini`, or `openai-compatible`)
     - `AI_API_KEY` (only on Render, never in frontend/APK)
     - `AI_MODEL`
4. **Deploy React Frontend on Vercel**:
   - Import repo in Vercel, set Root Directory to `frontend/`.
   - Build command: `npm run build`, Output directory: `dist`.
   - Set `VITE_API_BASE_URL=https://<your-render-app>.onrender.com/api`.
5. **Verify Live APIs, CORS, Auth, DB Persistence, and Android Sync**.

## Free-Tier Limitations & Honesty Notice
- **Render Free Web Service**: Sleeps after ~15 minutes of inactivity; cold starts take ~30–60 seconds on the first request. Free monthly instance hours are capped and uptime is not SLA-guaranteed.
- **MongoDB Atlas M0**: 512 MB storage limit and shared RAM/connections; suitable for personal progression and early users.
- **AI Free Tiers**: External LLM providers enforce strict RPM/TPM rate limits; LIFEQUEST automatically falls back to `RuleBasedAiProvider` whenever keys are omitted or quotas are exceeded so all core RPG systems continue working normally.
- **Vercel Hobby**: Non-commercial usage limits and bandwidth caps.
- No permanent free 24/7 uptime is guaranteed by third-party free tiers.
