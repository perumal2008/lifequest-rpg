# LIFEQUEST RPG
### Transform Your Real Life Into a Game. Level Up Through Real Achievements.

LIFEQUEST RPG is a full-stack, AI-assisted real-life RPG progression platform built with **React 18 + Custom CSS3**, **Java 17 + Spring Boot 3.3**, **MongoDB**, and **Capacitor Android (`com.perumal.lifequest`)**.

Web and Android share the exact same authentication, backend APIs, XP ledger, skill unlocks, workout progression, AI Game Master history, and MongoDB database.

---

## Core Integrity Principles

1. **No Fake Progression**: XP is only awarded on the backend after submitting completion evidence. Watching tutorials, opening the app, or planning never earns XP.
2. **Evidence-Based Attributes**: The 18 character attributes (`0–100` or `UNKNOWN`) never inflate automatically from XP; updates require verified assessments, completed projects, or approved evidence.
3. **Immutable XP Ledger**: Every XP award creates a unique `xp_transactions` record guarded against duplicate mission completions and offline replay.
4. **Honest Initialization**: Missing history stays `UNKNOWN`; unverified past achievements remain labeled `USER_REPORTED` until explicitly confirmed.
5. **Resilient AI Architecture**: All AI calls pass through the Spring Boot backend (`AI_API_KEY` is never shipped in React or the APK), validate user context against persisted MongoDB records, and degrade gracefully to a deterministic rule-based Game Master when AI is offline or rate-limited.

---

## Technology Stack (Pinned Stable Versions)

| Layer | Technology | Version |
|---|---|---|
| Frontend | React.js, React Router, Axios, Vite, Lucide Icons, Custom CSS3 | React 18.3.1, Router 6.28.0, Axios 1.7.9, Vite 6.0.7 |
| Backend | Java, Spring Boot, Spring Security, Spring Data MongoDB, Bean Validation, JJWT | Java 17, Spring Boot 3.3.6, JJWT 0.12.6 |
| Database | MongoDB / MongoDB Atlas | MongoDB 8.x (compatible 6/7/8) |
| AI | Configurable Provider (`openai-compatible` / `gemini` / `rule-based` fallback) | Backend `RestClient` |
| Android | Capacitor Core & Android | `@capacitor/core` 6.2.0, `@capacitor/android` 6.2.0 |
| Deployment | GitHub, Vercel (Frontend), Render (Backend), MongoDB Atlas (DB) | Free-tier-first |

---

## Repository Documentation (Stage 1 Deliverables)

- [System, AI & Android Architecture](docs/ARCHITECTURE.md)
- [MongoDB Database Schema (18 Collections)](docs/DATABASE_SCHEMA.md)
- [Backend REST API Specification](docs/API_SPEC.md)
- [Frontend UI/UX & 24-Screen Map](docs/UI_DESIGN.md)
- [Android APK & AAB Build Guide](docs/ANDROID_GUIDE.md)
- [Deployment & Free-Tier Guide](docs/DEPLOYMENT_GUIDE.md)

---

## Quick Start (Local Development)

### Prerequisites
- Java 17 (Temurin / OpenJDK 17)
- Node.js 20+ (tested on v24.19.0) & npm
- MongoDB running locally on `mongodb://localhost:27017` (or MongoDB Atlas URI)
- Optional: `AI_API_KEY` for live LLM responses (works out-of-the-box with built-in Rule-Based AI fallback if unset)

### 1. Configure Environment
Copy `.env.example` values or set shell environment variables for `JWT_SECRET` and `MONGODB_URI`.

### 2. Run Backend
```powershell
cd backend
$env:JAVA_HOME="C:\Users\perum\AppData\Local\Programs\Eclipse Adoptium\jdk-17.0.20.1-hotspot"
.\mvnw.cmd spring-boot:run
```
Backend starts on `http://localhost:8080`.

### 3. Run Frontend
```powershell
cd frontend
npm install
npm run dev
```
Frontend starts on `http://localhost:5173`.

---

## Automation Scripts

- **Start / Stop Local Full-Stack (`lifequest_rpg` DB)**: [scripts/start-local.ps1](scripts/start-local.ps1) / [scripts/stop-local.ps1](scripts/stop-local.ps1)
- **Deployment Preflight & Secret Check**: [scripts/verify-deploy-readiness.ps1](scripts/verify-deploy-readiness.ps1)
- **Android APK / AAB Builder**: [frontend/scripts/build-android.ps1](frontend/scripts/build-android.ps1)
- **Render Blueprint**: [render.yaml](render.yaml)
- **GitHub Actions CI**: [.github/workflows/ci.yml](.github/workflows/ci.yml)
