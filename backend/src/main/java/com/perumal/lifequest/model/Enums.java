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
        // Intelligence & Knowledge
        ACADEMIC_INTELLIGENCE("Academic Intelligence"),
        GENERAL_KNOWLEDGE("General Knowledge"),
        MEMORY("Memory"),
        CONCENTRATION("Concentration"),
        CRITICAL_THINKING("Critical Thinking"),
        LOGICAL_REASONING("Logical Reasoning"),
        PROBLEM_SOLVING("Problem-Solving"),
        LEARNING_SPEED("Learning Speed"),

        // Government Examination Skills
        GENERAL_STUDIES("General Studies"),
        TAMIL_LANGUAGE("Tamil Language"),
        ENGLISH_LANGUAGE("English Language"),
        QUANTITATIVE_APTITUDE("Quantitative Aptitude"),
        MENTAL_ABILITY("Mental Ability"),
        CURRENT_AFFAIRS("Current Affairs"),
        EXAM_ACCURACY("Examination Accuracy"),
        EXAM_SPEED("Examination Speed"),

        // Physical Attributes
        STRENGTH("Strength"),
        STAMINA("Stamina"),
        ENDURANCE("Endurance"),
        AGILITY("Agility"),
        FLEXIBILITY("Flexibility"),
        VITALITY("Vitality"),
        RECOVERY("Recovery"),
        PHYSICAL_CONSISTENCY("Physical Consistency"),

        // Personal Development & Core Tech/Career
        DISCIPLINE("Discipline"),
        CONSISTENCY("Consistency"),
        COMMUNICATION("Communication"),
        CREATIVITY("Creativity"),
        TIME_MANAGEMENT("Time Management"),
        FINANCIAL_KNOWLEDGE("Financial Knowledge"),
        EMOTIONAL_INTELLIGENCE("Emotional Intelligence"),
        CAREER_READINESS("Career Readiness"),
        PHYSICAL_FITNESS("Physical Fitness"),
        PROGRAMMING_SKILLS("Programming Skills"),
        CYBERSECURITY("Cybersecurity"),
        AI_AND_MACHINE_LEARNING("AI and Machine Learning"),
        FULL_STACK_DEVELOPMENT("Full-Stack Development");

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
        GOV_READING_QUEST(15),
        SCHEDULE_QUEST(5),
        BOSS_RAID(80),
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
        KNOWLEDGE("Knowledge Tree"),
        TAMIL_NADU("Tamil Nadu Tree"),
        APTITUDE("Aptitude Tree"),
        PHYSICAL("Physical Tree"),
        PERSONAL_DEVELOPMENT("Personal Development"),
        COMPUTER_SCIENCE("Computer Science"),
        PROGRAMMING("Programming"),
        FULL_STACK("Full-Stack Development"),
        CYBERSECURITY("Cybersecurity"),
        AI_ML_LLMS("AI/ML and LLMs"),
        COMMUNICATION("Communication"),
        FINANCE("Finance"),
        PSYCHOLOGY("Psychology"),
        PRODUCTIVITY("Productivity");

        private final String displayName;
        SkillTreeCategory(String displayName) { this.displayName = displayName; }
        public String getDisplayName() { return displayName; }
    }

    public enum SkillStatus {
        LOCKED, IN_PROGRESS, UNLOCKED
    }

    public enum AchievementCategory {
        ACADEMIC, GOVERNMENT_EXAM, PROGRAMMING, PROJECT, CYBERSECURITY, AI_ML,
        CAREER, COMMUNICATION, FITNESS, PHYSICAL, CONSISTENCY, PERSONAL_DEVELOPMENT
    }

    public enum AchievementRarity {
        COMMON, UNCOMMON, RARE, EPIC, LEGENDARY
    }

    public enum WorkoutFocus {
        STRENGTH, CARDIO, ENDURANCE, RUNNING, WALKING, MOBILITY, FLEXIBILITY, CORE, BODYWEIGHT, RECOVERY, CONDITIONING
    }

    public enum WorkoutStatus {
        AVAILABLE, COMPLETED, SKIPPED_REST_DAY
    }

    public enum AiLearningMode {
        GENERAL_GM, ACADEMIC, PROGRAMMING, CYBERSECURITY, AI_ML, CAREER, PERSONAL_GROWTH
    }

    public enum NotificationType {
        DAILY_REMINDER, MISSION_DEADLINE, STREAK_REMINDER, WEEKLY_REPORT,
        LEVEL_UP, ACHIEVEMENT_UNLOCK, WORKOUT_REMINDER, SCHEDULE_REMINDER,
        BOSS_DEFEATED, WEEKLY_CHALLENGE
    }

    public enum ClaimVerificationState {
        USER_REPORTED, VERIFIED
    }
}
