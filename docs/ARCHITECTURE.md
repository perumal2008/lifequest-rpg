# LIFEQUEST RPG — Stage 1 Architecture Blueprint

## 1. Complete System Architecture

```
+-----------------------------------------------------------------------+
|                           CLIENT PLATFORMS                            |
|                                                                       |
|  +-----------------------------+   +-------------------------------+  |
|  |   Web App (Vercel)          |   | Android APK (Capacitor 6)     |  |
|  |   React 18 + Router 6       |   | com.perumal.lifequest         |  |
|  |   Custom Dark RPG CSS3      |   | Safe Area + Local Notifs      |  |
|  |   Axios + Token Refresh     |   | Offline Cache + Sync Queue    |  |
|  +--------------+--------------+   +---------------+---------------+  |
+-----------------|----------------------------------|------------------+
                  | HTTPS REST + JSON (Bearer JWT)   |
                  v                                  v
+-----------------------------------------------------------------------+
|                    SPRING BOOT 3.3 REST API (Render)                  |
|                                                                       |
|  Security Chain: RateLimitFilter -> JwtAuthFilter -> RBAC/OwnerCheck  |
|                                                                       |
|  +-------------------+ +-------------------+ +---------------------+  |
|  | Auth & User       | | RPG Core Engine   | | Tracking & Reports  |  |
|  | - Register/Login  | | - Profile/Assess  | | - START/UPDATE/END  |  |
|  | - BCrypt + JWT    | | - 18 Attributes   | | - Daily/Weekly/Mo   |  |
|  | - Reset/Refresh   | | - XP Ledger       | | - Streak Calculator |  |
|  +-------------------+ | - Missions/Bosses | +---------------------+  |
|  +-------------------+ | - 10 Skill Trees  | +---------------------+  |
|  | Fitness Engine    | | - Achievements    | | AI Game Master      |  |
|  | - Readiness Gate  | +-------------------+ | - Provider Abstract |  |
|  | - Safe Progression|                       | - 15 Chat Commands  |  |
|  | - Medical Warnings|                       | - 6 Learning Modes  |  |
|  +-------------------+                       | - Rule Fallback     |  |
|                                              +----------+----------+  |
+---------------------------------------------------------|-------------+
                          |                               |
            Spring Data   |                               | Server-Side
            MongoDB       v                               v Outbound HTTPS
               +--------------------+         +-----------------------+
               | MongoDB Atlas      |         | External LLM API      |
               | 18 Collections     |         | (Gemini / OpenAI-API) |
               | Indexed + Isolated |         | Optional + Key-Safe   |
               +--------------------+         +-----------------------+
```

---

## 2. Complete Folder Structure

```text
lifequest-rpg/
├── README.md
├── .gitignore
├── .env.example
├── docs/
│   ├── ARCHITECTURE.md
│   ├── DATABASE_SCHEMA.md
│   ├── API_SPEC.md
│   ├── UI_DESIGN.md
│   ├── ANDROID_GUIDE.md
│   └── DEPLOYMENT_GUIDE.md
├── backend/
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd / .mvn/
│   ├── Dockerfile
│   ├── render.yaml
│   └── src/
│       ├── main/java/com/perumal/lifequest/
│       │   ├── LifequestApplication.java
│       │   ├── common/          (ApiResponse, BusinessException, GlobalExceptionHandler)
│       │   ├── config/          (AppProperties, SecurityConfig, MongoConfig, SeedDataInitializer)
│       │   ├── security/        (JwtService, JwtAuthenticationFilter, RateLimitingFilter, UserDetailsServiceImpl)
│       │   ├── model/           (18 MongoDB @Document models + RPG enums)
│       │   ├── repository/      (MongoRepository interfaces with user-scoped queries)
│       │   ├── dto/             (Bean-validated request/response DTOs)
│       │   ├── service/         (Domain services enforcing XP, attribute, skill & audit rules)
│       │   ├── ai/              (AiProvider, GeminiAiProvider, OpenAiCompatibleProvider, RuleBasedAiProvider, CommandExecutor)
│       │   └── controller/      (REST controllers mapped under /api/**)
│       ├── main/resources/
│       │   └── application.yml
│       └── test/java/com/perumal/lifequest/
│           └── (Unit + MockMvc + Integration test suites)
└── frontend/
    ├── package.json
    ├── vite.config.js
    ├── index.html
    ├── capacitor.config.json
    ├── vercel.json
    ├── .env.example
    ├── android/                 (Capacitor Android native project: com.perumal.lifequest)
    └── src/
        ├── main.jsx
        ├── App.jsx
        ├── styles/              (Design tokens, layout, components, animations, mobile safe-area)
        ├── services/            (apiClient, offlineQueue, capacitorBridge, localNotifications)
        ├── context/             (AuthContext, OfflineContext, ToastContext, ViewContext)
        ├── components/          (Sidebar, BottomNav, TopBar, XpBar, MissionCard, SkillGraph, etc.)
        ├── pages/               (All 24 screens)
        └── __tests__/           (Vitest + Testing Library component/service tests)
```

---

## 3. AI Integration Architecture

- **Strict Server-Side Boundary**: React and Capacitor Android call `/api/ai/*` endpoints only. `AI_API_KEY` stays strictly on the Spring Boot server.
- **Provider Abstraction (`AiProvider` interface)**:
  1. `GeminiAiProvider`: Uses Spring `RestClient` against Google Gemini REST API when `AI_PROVIDER=gemini` and `AI_API_KEY` is present.
  2. `OpenAiCompatibleProvider`: Supports OpenAI / Groq / Together / OpenRouter compatible chat completions when `AI_PROVIDER=openai-compatible`.
  3. `RuleBasedAiProvider`: Deterministic offline-capable RPG strategist using the player's actual MongoDB profile, weak attributes, streak, pending missions, and skill prerequisites. Automatically activates when `AI_PROVIDER=rule-based`, key is empty, rate limits hit, or upstream times out.
- **AI Integrity Guardrails**:
  - Context assembler injects *only* the authenticated user's persisted MongoDB facts (`VERIFIED` vs `USER_REPORTED` vs `UNKNOWN`).
  - System prompts explicitly prohibit inventing past XP, faking completions, or returning raw database mutations.
  - AI-generated missions are validated by `MissionEngineService` (capped XP ranges, required fields, `aiGenerated=true`) and created as `AVAILABLE` or `ACTIVE` missions—never auto-completed.
  - Programming mode enforces hints-first guidance when `hintsOnly=true`; Cybersecurity mode restricts labs to local/authorized defensive sandboxes.
- **15 Chat & Dashboard Commands**:
  `PROFILE`, `STATS`, `START DAY`, `UPDATE`, `END DAY`, `MISSIONS`, `SKILLS`, `ACHIEVEMENTS`, `WEEKLY REPORT`, `MONTHLY REPORT`, `BOSS BATTLE`, `LEVEL UP`, `WEAKNESS`, `NEXT QUEST`, `RESET VIEW`.

---

## 4. Android Integration Architecture (Capacitor)

- **App Identity**: `LIFEQUEST RPG`, package `com.perumal.lifequest`, compiled from `frontend/dist` into `frontend/android`.
- **Same Account & Backend Sync**: Android points `VITE_API_BASE_URL` to the production Render HTTPS API (or `http://10.0.2.2:8080/api` for Android Emulator local testing).
- **Safe Offline Mode**:
  - Network status tracked via `@capacitor/network` + browser `online`/`offline` events.
  - Read-only snapshots (profile, attributes, active missions, skill tree, achievements) are cached locally for offline viewing with a prominent **Offline Snapshot** banner.
  - Supported offline actions (e.g., mission completion evidence submission, workout completion) are stored in a persistent `offline_sync_queue` with a unique `clientSyncId` UUID—NEVER awarding local XP or claiming server confirmation while offline.
  - Upon reconnect, queued actions flush sequentially to the backend, where unique constraints on `(userId, missionId)` and `clientSyncId` reject replays and resolve conflicts deterministically.
- **Notifications**: `@capacitor/local-notifications` requests explicit OS permission before scheduling daily reminders, workout reminders, streak nudges, and displays level-up / achievement alerts.

---

## 5. Development Roadmap (12 Stages)

1. **Stage 1 — Planning**: Architecture, 18-collection schema, REST API, 24-screen UI blueprint, AI/Android design.
2. **Stage 2 — Foundation**: Spring Boot 3.3 + MongoDB indexes/seeding, React 18 + Vite + custom dark RPG CSS system, Git hygiene.
3. **Stage 3 — Authentication & Onboarding**: Register, Login, Refresh JWT, Forgot/Reset password, Protected routes, Onboarding & honest initial profile assessment.
4. **Stage 4 — RPG Core**: Player classes/levels (500 XP/level), 18 attributes (0–100 / UNKNOWN + evidence), immutable XP ledger, Missions & Boss Battles, Achievements.
5. **Stage 5 — Skill System**: 10 interconnected skill trees with prerequisite DAG, practical challenges, verified assessments & unlock flow.
6. **Stage 6 — Tracking & Reports**: `START DAY` / `UPDATE` / `END DAY`, real streaks, Weekly & Monthly historical reports, Analytics.
7. **Stage 7 — AI Game Master**: Chat history, provider abstraction + rule-based fallback, 15 commands, 6 learning modes, mission generation & answer/code evaluation.
8. **Stage 8 — Fitness, Notifications & Privacy**: Readiness onboarding, safe progressive workouts + medical guards, Notification Centre, Audit logs, JSON data export.
9. **Stage 9 — Website UI/UX Refinement**: All 24 responsive screens, desktop sidebar + mobile bottom bar, SVG skill tree & charts.
10. **Stage 10 — Android Capacitor**: Capacitor 6 setup, `android/` project (`com.perumal.lifequest`), icons/splash/status-bar, offline queue, APK/AAB build guide.
11. **Stage 11 — Deployment**: Render (`render.yaml`, `Dockerfile`), Vercel (`vercel.json`), MongoDB Atlas free-tier setup & limits documentation.
12. **Stage 12 — Full Verification**: JUnit/MockMvc backend tests, Vitest frontend tests, live API + MongoDB E2E flow checks, security review, final documentation.
