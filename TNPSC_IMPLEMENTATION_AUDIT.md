# TNPSC Exam Centre — Phase 1 Implementation Audit

## 1. Existing Repository Architecture

### Frontend (`frontend/`)
- **Framework & Build:** React 18 + Vite 6 + React Router v6 (`App.jsx` with lazy-loaded routes).
- **HTTP & State:** Axios (`apiClient.js` with JWT Bearer interceptor and refresh flow), `AuthContext`, `ThemeContext` (Shadow Awakening dark mode & Sky Glass Awakening light mode), `GameUiContext`, `ToastContext`, `OfflineContext`, `ConnectionContext`.
- **Navigation & Layout:** `AppShell.jsx` wraps `DesktopSidebar.jsx`, `MobileHeader.jsx`, `BottomNavigation.jsx`, `PlayerHUD.jsx`, and `RightStatusPanel.jsx`.
- **Styling & Icons:** Custom CSS design system (`index.css`, `tokens.css` / theme CSS variables) + `lucide-react` + `framer-motion`.
- **Testing:** Vitest + React Testing Library (`frontend/src/__tests__/`).

### Backend (`backend/`)
- **Framework:** Java 17 + Spring Boot 3.3.6 + Spring Security (stateless JWT) + Spring Data MongoDB.
- **Auth & Identity:** `AuditLogService.currentUserId()` resolves authenticated `UserAccount` ID from `SecurityContextHolder`.
- **AI Layer:** `LlmRouterService.java` + `RuleBasedAiProvider.java` configured via `app.ai.*` (`AI_PROVIDER`, `AI_API_KEY`, `AI_MODEL`, `AI_TIMEOUT_MS`).
- **XP & Progression:** `XpLedgerService.awardVerifiedXp(...)` provides idempotent XP ledger transactions.
- **Error Handling & Security:** Global exception handler with `BusinessException` + `ApiResponse` wrapper, rate limiting, and CORS configuration (`APP_CORS_ALLOWED_ORIGINS`).
- **Testing:** JUnit 5 + Spring Boot Test (`@ActiveProfiles("test")`, local MongoDB test instance).

### Deployment
- **Frontend:** Vercel (`https://lifequest-rpg-seven.vercel.app`)
- **Backend:** Render (`render.yaml`, Docker runtime, `/api/health`)
- **Database:** MongoDB Atlas (`MONGODB_URI`)

## 2. Public Reference Inspection (`https://www.tnexammaster.in/mock`)
Observed visible UX patterns (no proprietary code, APIs, or copyrighted question banks copied):
- **Landing Architecture:** Exam group tabs (`Group 4`, `Group 1`, `Group 2/2A`, `Others`), collapsible/list cards for Previous Year Papers (2025, 2024, 2022, 2019, 2018, 2016, 2014, 2013, 2012 for Group 4; plus Group 1, Group 2/2A, Others), question counts, Tamil/English language toggles, `Practice` & `Test` buttons, and a `Full Mock Test` card (`3 hrs`, `200 Qs`).
- **Practice Mode:** Single-question view with A–D options, instant correctness highlighting, `Prev` / `Skip` / `Next` controls, Question Palette, and Q&A review mode. (LIFEQUEST enhances this with untimed mode, rich explanations for correct & wrong options, and Gemini AI topic generation.)
- **Test Mode:** Header with exam title, countdown timer, progress, language selector, and `Submit` button; question card with `Clear response`, `Mark for review`, `Previous`, `Save and Next`; interactive Question Palette; and a summary submission confirmation modal.
