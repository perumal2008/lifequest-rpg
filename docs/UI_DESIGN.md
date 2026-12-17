# LIFEQUEST RPG — Frontend UI/UX Design & 24-Screen Map

## Aesthetic Direction
- **Theme**: AAA Dark-Fantasy + Holographic MMORPG Interface (deep black `#08090D`, dark charcoal `#10131B`, dark navy `#111827`, gold `#E8B84A`, electric blue `#46A5FF`, purple `#A66BFF`, emerald `#32D69A`, crimson `#FF5B67`).
- **CSS Architecture**: Pure custom CSS3 with CSS variables (`tokens.css`), 3-zone desktop & dedicated mobile layouts (`layout.css`), layered glass HUD panels & animations (`components.css`), reduced-motion support, zero Bootstrap or Tailwind.
- **Navigation**:
  - **Desktop (`>= 1240px`)**: Three-Zone PC RPG Layout (`DesktopSidebar` collapsible left panel + `PlayerHUD` & Center Game World + `RightStatusPanel` 18 clickable attributes) + collapsible `THE SYSTEM` AI Dock.
  - **Mobile / Android (`< 960px`)**: Dedicated Portrait Game UI (`MobileHeader` compact HUD + Mobile Home Cards + `BottomNavigation` 5 tabs: `HOME`, `QUESTS`, `SKILLS`, `AI SYSTEM`, `PROFILE` + safe-area handling).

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
| 10 | Quest Board | `/missions` | Protected |
| 10b | Main Quests | `/missions/main` | Protected |
| 10c | Quest Detail | `/missions/:id` | Protected |
| 11 | Daily Missions | `/missions/daily` | Protected |
| 12 | Weekly Missions | `/missions/weekly` | Protected |
| 13 | Monthly Missions | `/missions/monthly` | Protected |
| 14 | Boss Battles | `/missions/boss` | Protected |
| 15 | Interactive Skill Tree | `/skills` | Protected |
| 16 | Trophy Gallery (Achievements) | `/achievements` | Protected |
| 16b | Inventory & Earned Loadout | `/inventory` | Protected |
| 17 | Workout Missions | `/workouts` | Protected |
| 18 | AI Game Master | `/ai` | Protected |
| 19 | AI Learning Modes | `/ai/modes` | Protected |
| 20 | Analytics | `/analytics` | Protected |
| 21 | Career Development | `/career` | Protected |
| 22 | Notification Centre | `/notifications` | Protected |
| 23 | Settings | `/settings` | Protected |
| 24 | Privacy and Data Export | `/privacy` | Protected |
