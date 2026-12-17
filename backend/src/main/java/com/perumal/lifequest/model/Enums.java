package com.perumal.lifequest.model;

public final class Enums {
    private Enums() {}

    public enum PlayerClass {
        CYBERSECURITY_APPRENTICE("Cybersecurity Apprentice"),
        FULL_STACK_DEVELOPER("Full-Stack Developer"),
        AI_ENGINEER_IN_TRAINING("AI Engineer in Training"),
        SOFTWARE_ENGINEER("Software Engineer"),
        SCHOLAR("Scholar"),
        PRODUCTIVITY_STRATEGIST("Productivity Strategist"),
        BALANCED_SPECIALIST("Balanced Specialist");

        private final String displayName;
        PlayerClass(String displayName) { this.displayName = displayName; }
        public String getDisplayName() { return displayName; }
    }

    public enum AttributeKey {
        ACADEMIC_INTELLIGENCE("Academic Intelligence"),
        PROGRAMMING_SKILLS("Programming Skills"),
        PROBLEM_SOLVING("Problem-Solving"),
        CYBERSECURITY("Cybersecurity"),
        AI_AND_MACHINE_LEARNING("AI and Machine Learning"),
        FULL_STACK_DEVELOPMENT("Full-Stack Development"),
        COMMUNICATION("Communication"),
        CREATIVITY("Creativity"),
        CRITICAL_THINKING("Critical Thinking"),
        CONSISTENCY("Consistency"),
        DISCIPLINE("Discipline"),
        CONCENTRATION("Concentration"),
        TIME_MANAGEMENT("Time Management"),
        FINANCIAL_KNOWLEDGE("Financial Knowledge"),
        GENERAL_KNOWLEDGE("General Knowledge"),
        PHYSICAL_FITNESS("Physical Fitness"),
        EMOTIONAL_INTELLIGENCE("Emotional Intelligence"),
        CAREER_READINESS("Career Readiness");

        private final String displayName;
        AttributeKey(String displayName) { this.displayName = displayName; }
        public String getDisplayName() { return displayName; }
    }

    public enum AttributeStatus {
        UNKNOWN, ESTIMATED, VERIFIED
    }

    public enum MissionCategory {
        MAIN, DAILY, WEEKLY, MONTHLY, SIDE_QUEST, BOSS_BATTLE
    }

    public enum MissionDifficulty {
        EASY, MEDIUM, HARD, BOSS, ADAPTIVE
    }

    public enum MissionStatus {
        AVAILABLE, ACTIVE, COMPLETED, FAILED, POSTPONED, CANCELLED
    }

    public enum ActivityCategory {
        STUDY(20),
        PROGRAMMING(30),
        ASSIGNMENT(25),
        LAB(30),
        PROJECT(40),
        CYBERSECURITY(30),
        BOOK_NOTES(20),
        PRESENTATION(50),
        INTERVIEW(40),
        FITNESS(30),
        WEEKLY_GOAL(50),
        CAREER(100),
        SKILL_ASSESSMENT(35),
        ADJUSTMENT(0);

        private final long defaultXp;
        ActivityCategory(long defaultXp) { this.defaultXp = defaultXp; }
        public long getDefaultXp() { return defaultXp; }
    }

    public enum VerificationStatus {
        VERIFIED, AUDITED_ADJUSTMENT, REJECTED
    }

    public enum SkillTreeCategory {
        COMPUTER_SCIENCE("Computer Science"),
        PROGRAMMING("Programming"),
        FULL_STACK("Full-Stack Development"),
        CYBERSECURITY("Cybersecurity"),
        AI_ML_LLMS("AI/ML and LLMs"),
        COMMUNICATION("Communication"),
        FINANCE("Finance"),
        PSYCHOLOGY("Psychology"),
        PRODUCTIVITY("Productivity"),
        PERSONAL_DEVELOPMENT("Personal Development");

        private final String displayName;
        SkillTreeCategory(String displayName) { this.displayName = displayName; }
        public String getDisplayName() { return displayName; }
    }

    public enum SkillStatus {
        LOCKED, IN_PROGRESS, UNLOCKED
    }

    public enum AchievementCategory {
        ACADEMIC, PROGRAMMING, PROJECT, CYBERSECURITY, AI_ML,
        CAREER, COMMUNICATION, FITNESS, CONSISTENCY, PERSONAL_DEVELOPMENT
    }

    public enum AchievementRarity {
        COMMON, UNCOMMON, RARE, EPIC, LEGENDARY
    }

    public enum WorkoutFocus {
        STRENGTH, CARDIO, ENDURANCE, MOBILITY, FLEXIBILITY, CORE, RECOVERY
    }

    public enum WorkoutStatus {
        AVAILABLE, COMPLETED, SKIPPED_REST_DAY
    }

    public enum AiLearningMode {
        GENERAL_GM, ACADEMIC, PROGRAMMING, CYBERSECURITY, AI_ML, CAREER, PERSONAL_GROWTH
    }

    public enum NotificationType {
        DAILY_REMINDER, MISSION_DEADLINE, STREAK_REMINDER, WEEKLY_REPORT,
        LEVEL_UP, ACHIEVEMENT_UNLOCK, WORKOUT_REMINDER
    }

    public enum ClaimVerificationState {
        USER_REPORTED, VERIFIED
    }
}
