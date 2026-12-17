# LIFEQUEST RPG — Frontend UI/UX Design & 24-Screen Map

## Aesthetic Direction
- **Theme**: Serious Obsidian RPG Command Center (dark charcoal `#0b0e14`, obsidian navy `#111622`, elevated steel `#171e2e`, warm gold `#e5b84b`, arcane violet `#8b5cf6`, electric cyan-blue `#38bdf8`, emerald `#10b981`, crimson `#ef4444`).
- **CSS Architecture**: Pure custom CSS3 with CSS variables (`tokens.css`), CSS Grid/Flexbox (`layout.css`), RPG card frames & glowing XP bars (`components.css`), zero Bootstrap or Tailwind.
- **Navigation**:
  - **Desktop (`>= 960px`)**: Persistent Left Sidebar + Top Command Bar (level badge, XP bar, quick command palette `/`, online/offline sync indicator, notification bell).
  - **Mobile / Android (`< 960px`)**: Safe-area-aware Header + Compact Bottom Navigation Bar (Home, Missions, AI GM, Skills, More/Drawer).

## All 24 Application Screens

| # | Screen | Route | Auth |
|---|---|---|---|
| 1 | Splash Screen | `/splash` | Public |
| 2 | Welcome Screen | `/` | Public |
| 3 | Registration | `/register` | Public |
| 4 | Login | `/login` | Public |
| 5 | Forgot Password | `/forgot-password` | Public |
| 6 | Onboarding | `/onboarding` | Protected |
| 7 | Home Dashboard | `/dashboard` | Protected |
| 8 | Player Profile | `/profile` | Protected |
| 9 | Character Attributes | `/attributes` | Protected |
| 10 | Mission Board | `/missions` | Protected |
| 11 | Daily Missions | `/missions/daily` | Protected |
| 12 | Weekly Missions | `/missions/weekly` | Protected |
| 13 | Monthly Missions | `/missions/monthly` | Protected |
| 14 | Boss Battles | `/missions/boss` | Protected |
| 15 | Skill Trees | `/skills` | Protected |
| 16 | Achievements | `/achievements` | Protected |
| 17 | Workout Missions | `/workouts` | Protected |
| 18 | AI Game Master | `/ai` | Protected |
| 19 | AI Learning Modes | `/ai/modes` | Protected |
| 20 | Analytics | `/analytics` | Protected |
| 21 | Career Development | `/career` | Protected |
| 22 | Notification Centre | `/notifications` | Protected |
| 23 | Settings | `/settings` | Protected |
| 24 | Privacy and Data Export | `/privacy` | Protected |
