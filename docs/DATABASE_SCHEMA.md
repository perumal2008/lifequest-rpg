# LIFEQUEST RPG — MongoDB Database Schema (18 Collections)

All user-owned documents store `userId` (indexed) and enforce strict owner checks in backend services (`403 Forbidden` if accessed by another user). Timestamps are stored as UTC `Instant`.

## 1. `users`
- `_id`: String (ObjectId hex)
- `email`: String (**unique index**, lowercase trimmed)
- `passwordHash`: String (BCrypt strength 12)
- `role`: String (`PLAYER`)
- `refreshTokenHash`: String (SHA-256 hash of active refresh token)
- `refreshTokenExpiresAt`: Instant
- `passwordResetTokenHash`: String (nullable)
- `passwordResetExpiresAt`: Instant (nullable)
- `onboardingCompleted`: Boolean
- `notificationPreferences`: Embedded object (`dailyReminders`, `missionDeadlines`, `streakAlerts`, `weeklyReports`, `levelUpEvents`, `achievementUnlocks`, `workoutReminders`, `permissionGranted`)
- `createdAt`, `updatedAt`: Instant

## 2. `player_profiles`
- `_id`: String
- `userId`: String (**unique index**)
- `playerName`: String
- `avatarUrl`: String (optional)
- `education`, `institution`, `degreeSpecialization`, `currentSemester`: String (optional)
- `academicGoals`, `careerGoals`, `technicalInterests`, `learningGoals`, `fitnessGoals`: List\<String\>
- `preferredStudyHours`: String (optional)
- `availableDailyMinutes`: Integer (nullable -> `UNKNOWN` when omitted)
- `preferredMissionDifficulty`: Enum (`EASY`, `MEDIUM`, `HARD`, `ADAPTIVE`)
- `primaryClass`: Enum (`CYBERSECURITY_APPRENTICE`, `FULL_STACK_DEVELOPER`, `AI_ENGINEER_IN_TRAINING`, `SOFTWARE_ENGINEER`, `SCHOLAR`, `PRODUCTIVITY_STRATEGIST`, `BALANCED_SPECIALIST`)
- `secondarySpecializations`: List\<String\>
- `careerSpecialization`: String (`UNKNOWN` until clarified)
- `level`: Integer (starts at 1)
- `rank`: String (`Beginner`..`Elite`)
- `totalXp`: Long (starts at 0, derived from `xp_transactions`)
- `currentLevelXp`: Long
- `xpForNextLevel`: Long
- `currentStreak`, `bestStreak`: Integer
- `lastActiveDate`: LocalDate (nullable)
- `verifiedAchievements`: List\<HistoricalClaim\> (explicitly confirmed & evidenced)
- `userReportedAchievements`: List\<HistoricalClaim\> (unverified historical claims, 0 XP)
- `strengths`, `weaknesses`, `aiRecommendations`: List\<String\>
- `assessmentStatus`: String (`INITIALIZED_WITH_UNKNOWNS` / `ASSESSED`)
- `createdAt`, `updatedAt`: Instant

## 3. `attributes`
- `_id`: String
- `userId`: String (compound **unique index** on `(userId, attributeKey)`)
- `attributeKey`: Enum (18 required attributes: `ACADEMIC_INTELLIGENCE`, `PROGRAMMING_SKILLS`, `PROBLEM_SOLVING`, `CYBERSECURITY`, `AI_AND_MACHINE_LEARNING`, `FULL_STACK_DEVELOPMENT`, `COMMUNICATION`, `CREATIVITY`, `CRITICAL_THINKING`, `CONSISTENCY`, `DISCIPLINE`, `CONCENTRATION`, `TIME_MANAGEMENT`, `FINANCIAL_KNOWLEDGE`, `GENERAL_KNOWLEDGE`, `PHYSICAL_FITNESS`, `EMOTIONAL_INTELLIGENCE`, `CAREER_READINESS`)
- `displayName`: String
- `currentScore`: Integer (nullable; `null` represents `UNKNOWN`, never auto-inflated; range `0–100`)
- `previousScore`: Integer (nullable)
- `status`: Enum (`UNKNOWN`, `ESTIMATED`, `VERIFIED`)
- `evidence`: List\<String\>
- `assessmentDate`: Instant (nullable)
- `assessmentMethod`: String (`INITIAL_ASSESSMENT`, `PRACTICAL_CHALLENGE`, `PROJECT_EVIDENCE`, `AI_RECOMMENDED_APPROVED`)
- `improvementHistory`: List\<AttributeDelta\> (`fromScore`, `toScore`, `reason`, `evidence`, `assessedAt`, `approvedByUser`)
- `currentWeakness`: String
- `improvementMissions`: List\<String\>
- `nextMilestone`: String
- `pendingAiRecommendation`: Embedded `{ recommendedScore, reason, requiredEvidence, proposedAt }` (nullable; requires explicit evidence + approval)

## 4. `xp_transactions` (Immutable Ledger)
- `_id`: String
- `userId`: String (indexed `(userId, completionTimestamp desc)`)
- `missionId`: String (nullable)
- `activityId`: String (nullable)
- `activityCategory`: Enum (`STUDY`, `PROGRAMMING`, `ASSIGNMENT`, `LAB`, `PROJECT`, `CYBERSECURITY`, `BOOK_NOTES`, `PRESENTATION`, `INTERVIEW`, `FITNESS`, `WEEKLY_GOAL`, `CAREER`, `SKILL_ASSESSMENT`, `ADJUSTMENT`)
- `xpAmount`: Long (server-computed)
- `completionEvidence`: String (required)
- `completionTimestamp`: Instant
- `verificationStatus`: Enum (`VERIFIED`, `AUDITED_ADJUSTMENT`, `REJECTED`)
- `transactionUid`: String (**unique index**)
- `clientSyncId`: String (nullable, **sparse unique index** on `(userId, clientSyncId)` for offline deduplication)
- `note`: String

## 5. `missions`
- `_id`: String
- `userId`: String (indexed `(userId, status, category)`)
- `title`: String
- `category`: Enum (`MAIN`, `DAILY`, `WEEKLY`, `MONTHLY`, `SIDE_QUEST`, `BOSS_BATTLE`)
- `description`: String
- `difficulty`: Enum (`EASY`, `MEDIUM`, `HARD`, `BOSS`)
- `objective`: String
- `requiredTasks`: List\<String\>
- `expectedDurationMinutes`: Integer
- `xpReward`: Long (validated against backend category caps)
- `activityCategory`: Enum
- `targetAttribute`: Enum (nullable)
- `completionCriteria`: String
- `evidenceRequirements`: String
- `dueDate`: Instant (nullable)
- `status`: Enum (`AVAILABLE`, `ACTIVE`, `COMPLETED`, `FAILED`, `POSTPONED`, `CANCELLED`)
- `completionTimestamp`: Instant (nullable)
- `aiGenerated`: Boolean
- `aiRationale`: String (nullable)
- `repeatableCycleKey`: String (nullable, e.g., `2026-12-17` for daily)
- `createdAt`, `updatedAt`: Instant

## 6. `mission_completions`
- `_id`: String
- `userId`: String (compound **unique index** `(userId, missionId)` preventing duplicate awards for a mission)
- `missionId`: String
- `xpTransactionId`: String
- `evidenceSubmitted`: String
- `learningOutcome`: String
- `durationMinutesSpent`: Integer
- `completedAt`: Instant
- `clientSyncId`: String (nullable)

## 7. `achievements` (Catalog)
- `_id`: String
- `code`: String (**unique index**)
- `name`: String
- `description`: String
- `category`: Enum (10 categories: `ACADEMIC`, `PROGRAMMING`, `PROJECT`, `CYBERSECURITY`, `AI_ML`, `CAREER`, `COMMUNICATION`, `FITNESS`, `CONSISTENCY`, `PERSONAL_DEVELOPMENT`)
- `icon`: String
- `rarity`: Enum (`COMMON`, `UNCOMMON`, `RARE`, `EPIC`, `LEGENDARY`)
- `unlockCondition`: String
- `conditionType`: String (machine-evaluated rule key)
- `conditionThreshold`: Long

## 8. `user_achievements`
- `_id`: String
- `userId`: String (compound **unique index** `(userId, achievementCode)`)
- `achievementCode`: String
- `achievementName`: String
- `category`: Enum
- `rarity`: Enum
- `icon`: String
- `evidence`: String
- `unlockedAt`: Instant

## 9. `skills` (Catalog — 10 Interconnected Trees)
- `_id`: String
- `code`: String (**unique index**)
- `treeCategory`: Enum (`COMPUTER_SCIENCE`, `PROGRAMMING`, `FULL_STACK`, `CYBERSECURITY`, `AI_ML_LLMS`, `COMMUNICATION`, `FINANCE`, `PSYCHOLOGY`, `PRODUCTIVITY`, `PERSONAL_DEVELOPMENT`)
- `name`: String
- `description`: String
- `prerequisites`: List\<String\> (skill codes, including cross-tree edges)
- `learningMilestones`: List\<String\>
- `practicalChallenge`: String
- `assessmentQuestion`: String
- `assessmentCriteria`: String
- `xpReward`: Long (awarded once upon verified unlock)
- `tier`: Integer (1–4)

## 10. `user_skills`
- `_id`: String
- `userId`: String (compound **unique index** `(userId, skillCode)`)
- `skillCode`: String
- `status`: Enum (`LOCKED`, `IN_PROGRESS`, `UNLOCKED`)
- `completedMilestones`: List\<String\>
- `challengeSubmission`: String
- `assessmentAnswer`: String
- `completionEvidence`: String
- `unlockedAt`: Instant (nullable)

## 11. `workouts`
- `_id`: String
- `userId`: String (indexed `(userId, createdAt desc)`)
- `recordType`: Enum (`READINESS_PROFILE`, `WORKOUT_MISSION`)
- `readiness`: Embedded `{ fitnessExperience, currentAbility, availableEquipment, availableTrainingDays, trainingDurationMinutes, fitnessGoals, physicalLimitations, assessedAt }`
- `title`: String
- `focusCategory`: Enum (`STRENGTH`, `CARDIO`, `ENDURANCE`, `MOBILITY`, `FLEXIBILITY`, `CORE`, `RECOVERY`)
- `difficulty`: Enum (`BEGINNER`, `MODERATE`, `PROGRESSIVE`)
- `warmup`: String
- `exercises`: List\<ExerciseItem\> (`name`, `sets`, `repsOrDuration`, `restSeconds`, `techniqueInstructions`)
- `cooldownAndRecovery`: String
- `safetyNotice`: String (always includes stop-and-seek-medical-care guidance)
- `completionCriteria`: String
- `xpReward`: Long (20–40 XP configurable)
- `status`: Enum (`AVAILABLE`, `COMPLETED`, `SKIPPED_REST_DAY`)
- `completionEvidence`: String
- `completedAt`: Instant (nullable)

## 12. `daily_logs`
- `_id`: String
- `userId`: String (compound **unique index** `(userId, logDate)`)
- `logDate`: LocalDate
- `dayStartedAt`: Instant
- `dayEndedAt`: Instant (nullable)
- `dailyXpTarget`: Long
- `xpEarned`: Long (calculated from `xp_transactions` for that date)
- `generatedMissionIds`: List\<String\>
- `completedMissionIds`: List\<String\>
- `missedMissionIds`: List\<String\>
- `productivityRating`: Integer (nullable until `END DAY`)
- `summaryNotes`: String
- `improvementSuggestions`: List\<String\>
- `tomorrowPriorities`: List\<String\>

## 13. `weekly_reports`
- `_id`: String
- `userId`: String (compound **unique index** `(userId, weekStartDate)`)
- `weekStartDate`, `weekEndDate`: LocalDate
- `xpEarned`: Long
- `missionsCompleted`, `missionsMissed`: Integer
- `completionRate`: Double
- `consistencyDays`: Integer
- `domainBreakdown`: Map\<String, Long\>
- `biggestImprovement`, `weakestArea`, `performanceRating`: String
- `nextWeekRecommendations`: List\<String\>
- `generatedAt`: Instant

## 14. `monthly_reports`
- `_id`: String
- `userId`: String (compound **unique index** `(userId, monthKey)`)
- `monthKey`: String (`YYYY-MM`)
- `xpEarned`: Long
- `levelsGained`: Integer
- `skillsUnlocked`, `achievementsUnlocked`: Integer
- `goalsCompleted`, `goalsMissed`: Integer
- `attributeDeltas`: List\<String\>
- `careerReadinessSummary`, `academicSummary`, `fitnessSummary`: String
- `nextMonthRoadmap`: List\<String\>
- `generatedAt`: Instant

## 15. `ai_conversations`
- `_id`: String
- `userId`: String (indexed `(userId, updatedAt desc)`)
- `title`: String
- `learningMode`: Enum (`GENERAL_GM`, `ACADEMIC`, `PROGRAMMING`, `CYBERSECURITY`, `AI_ML`, `CAREER`, `PERSONAL_GROWTH`)
- `createdAt`, `updatedAt`: Instant

## 16. `ai_messages`
- `_id`: String
- `conversationId`: String (indexed `(conversationId, createdAt asc)`)
- `userId`: String (indexed)
- `role`: Enum (`USER`, `ASSISTANT`, `SYSTEM`)
- `content`: String
- `commandExecuted`: String (nullable)
- `providerUsed`: String (`rule-based-fallback`, `gemini`, `openai-compatible`)
- `structuredPayload`: Map\<String, Object\> (nullable: missions suggested, review feedback, etc.)
- `createdAt`: Instant

## 17. `notifications`
- `_id`: String
- `userId`: String (indexed `(userId, read, createdAt desc)`)
- `type`: Enum (`DAILY_REMINDER`, `MISSION_DEADLINE`, `STREAK_REMINDER`, `WEEKLY_REPORT`, `LEVEL_UP`, `ACHIEVEMENT_UNLOCK`, `WORKOUT_REMINDER`)
- `title`: String
- `message`: String
- `read`: Boolean
- `actionRoute`: String
- `createdAt`: Instant

## 18. `audit_logs`
- `_id`: String
- `userId`: String (indexed `(userId, createdAt desc)`)
- `action`: String (`REGISTER`, `LOGIN`, `PASSWORD_RESET`, `MISSION_COMPLETE`, `XP_AWARDED`, `ATTRIBUTE_UPDATED`, `SKILL_UNLOCKED`, `AI_MISSION_GENERATED`, `DATA_EXPORT`, `PROFILE_UPDATED`)
- `resourceType`, `resourceId`: String
- `details`: String
- `ipAddress`: String
- `createdAt`: Instant
