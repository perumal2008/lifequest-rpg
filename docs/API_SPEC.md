# LIFEQUEST RPG — Backend REST API Specification

Base URL: `/api`
Response envelope:
```json
{
  "success": true,
  "message": "OK",
  "data": { ... },
  "timestamp": "2026-12-17T02:00:00Z"
}
```
Error envelope (`400`, `401`, `403`, `404`, `409`, `429`, `500`):
```json
{
  "success": false,
  "message": "Validation failed",
  "errors": { "field": "message" },
  "timestamp": "2026-12-17T02:00:00Z"
}
```

## Health & System
- `GET /api/health` — Public health probe (app & MongoDB connectivity status).

## Authentication (`/api/auth`)
- `POST /api/auth/register` — Register user + initialize PlayerProfile, 18 `UNKNOWN` Attributes, and UserSkill statuses.
- `POST /api/auth/login` — Authenticate via BCrypt, issue short-lived Access JWT + Refresh Token.
- `POST /api/auth/refresh` — Validate & rotate refresh token.
- `POST /api/auth/logout` — Revoke refresh token + audit log.
- `POST /api/auth/forgot-password` — Generate single-use password reset token (returns token preview only when `APP_DEV_RETURN_RESET_TOKEN=true` for local/demo verification; production uses email/secure channel).
- `POST /api/auth/reset-password` — Verify reset token and hash new password with BCrypt.

## Player & Attributes (`/api/player`)
- `GET /api/player/profile` — Full player profile, level/rank summary, verified vs user-reported achievements.
- `PUT /api/player/profile` — Update onboarding/profile goals and details.
- `POST /api/player/onboarding` — Submit initial onboarding + historical achievement claims (kept `USER_REPORTED` with 0 XP until confirmed with evidence).
- `POST /api/player/claims/{claimId}/confirm` — Confirm a reported achievement with verifiable evidence.
- `GET /api/player/stats` — Computed stats (daily/weekly/monthly XP, streaks, completed/pending counts, class, level progress).
- `GET /api/player/attributes` — List all 18 attributes (`0–100` or `UNKNOWN`).
- `POST /api/player/attributes/{key}/assess` — Submit evidence-backed attribute assessment (`0–100`, method, evidence).
- `POST /api/player/attributes/{key}/approve-ai` — Approve a pending AI attribute recommendation with user evidence.

## Missions (`/api/missions`)
- `GET /api/missions?category=&status=&page=0&size=20` — Paginated user missions.
- `POST /api/missions` — Create manual mission (server validates XP against category rules).
- `GET /api/missions/{id}` — Single mission detail (owner checked).
- `POST /api/missions/{id}/activate` — Transition `AVAILABLE -> ACTIVE`.
- `POST /api/missions/{id}/complete` — Require `evidence` + `learningOutcome`; enforce unique completion + idempotency key; award server-side XP; update streaks & evaluate achievements.
- `POST /api/missions/{id}/postpone` — Transition to `POSTPONED` with optional new due date.
- `POST /api/missions/{id}/cancel` — Transition to `CANCELLED` or `FAILED`.

## XP Ledger (`/api/xp`)
- `GET /api/xp/history?page=0&size=20` — Paginated immutable XP transactions.
- `GET /api/xp/summary` — Totals (today, 7d, 30d, all-time, category breakdown).

## Skill Trees (`/api/skills`)
- `GET /api/skills` — All 10 skill trees with user unlock status, prerequisites, milestones, and practical challenge.
- `GET /api/skills/progress` — Per-tree completion percentage and total unlocked count.
- `POST /api/skills/{code}/unlock` — Validates all prerequisites are `UNLOCKED` + requires practical challenge evidence & assessment answer; awards skill XP once.

## Achievements (`/api/achievements`)
- `GET /api/achievements` — Catalog merged with user unlock status, timestamps, rarity, and evidence.

## Workouts & Fitness (`/api/workouts`)
- `GET /api/workouts/readiness` — Fetch fitness readiness profile.
- `PUT /api/workouts/readiness` — Save fitness experience, ability, equipment, limitations.
- `GET /api/workouts` — List user's workout missions.
- `POST /api/workouts/generate` — Generate readiness-appropriate workout (requires readiness profile first; includes warm-up, recovery/rest-day logic, medical warnings).
- `POST /api/workouts/{id}/complete` — Log workout completion with effort/notes & clientSyncId; awards 20–40 XP.

## Daily Tracking & Reports (`/api/reports`)
- `POST /api/reports/day/start` — `START DAY`: evaluates goals/time, generates manageable daily missions, sets daily XP target.
- `POST /api/reports/day/update` — `UPDATE`: returns active missions & records evidence-backed completions.
- `POST /api/reports/day/end` — `END DAY`: computes real daily report, productivity rating, and tomorrow's priorities.
- `GET /api/reports/daily?date=YYYY-MM-DD` — Fetch daily log.
- `GET /api/reports/weekly` — Generate/fetch Weekly Report from persisted MongoDB records.
- `GET /api/reports/monthly` — Generate/fetch Monthly Report from persisted historical records.
- `GET /api/reports/analytics` — Aggregated charts data (XP trend, mission outcomes, attribute radar, consistency).

## AI Game Master (`/api/ai`)
- `GET /api/ai/conversations` — List user's AI conversations.
- `POST /api/ai/conversations` — Create conversation in chosen learning mode.
- `GET /api/ai/conversations/{id}/messages` — Fetch conversation message history.
- `DELETE /api/ai/conversations/{id}` — Clear/delete conversation.
- `POST /api/ai/chat` — Send message or `/` / natural command (`PROFILE`, `STATS`, `START DAY`, etc.), optionally `regenerate=true`.
- `POST /api/ai/generate-missions` — Generate personalized missions validated & saved via `MissionEngineService`.
- `POST /api/ai/analyse-progress` — Real-data weakness & progression analysis.
- `POST /api/ai/generate-challenge` — Mode-specific challenge (Programming hints-first, Cybersecurity controlled lab, AI/ML project, Academic quiz, Career mock interview).
- `POST /api/ai/evaluate-answer` — Evaluate user's code/answer submission cleanly without inventing XP.

## Notifications, Settings & Privacy (`/api/notifications`, `/api/privacy`)
- `GET /api/notifications` — List notifications & unread count.
- `POST /api/notifications/{id}/read` — Mark single read.
- `POST /api/notifications/read-all` — Mark all read.
- `PUT /api/notifications/preferences` — Update reminder toggles & permission state.
- `GET /api/privacy/export` — Export complete authenticated user dataset (JSON) + audit log entry.
- `GET /api/privacy/audit-logs` — View user's security & progression audit trail.
