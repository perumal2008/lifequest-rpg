package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "users")
public class UserAccount {
    @Id
    private String id;

    @Indexed(unique = true)
    private String email;

    private String passwordHash;
    private String role = "PLAYER";
    private String refreshTokenHash;
    private Instant refreshTokenExpiresAt;
    private String passwordResetTokenHash;
    private Instant passwordResetExpiresAt;
    private boolean onboardingCompleted = false;
    private NotificationPreferences notificationPreferences = new NotificationPreferences();
    private QuestPreferences questPreferences = new QuestPreferences();
    private Instant createdAt;
    private Instant updatedAt;

    public static class QuestPreferences {
        private List<Enums.SkillTreeCategory> selectedSkillTrees = new ArrayList<>();
        private boolean configured = false;
        private String lastGeneratedCycleKey;

        public List<Enums.SkillTreeCategory> getSelectedSkillTrees() { return selectedSkillTrees; }
        public void setSelectedSkillTrees(List<Enums.SkillTreeCategory> selectedSkillTrees) {
            this.selectedSkillTrees = selectedSkillTrees != null ? selectedSkillTrees : new ArrayList<>();
        }
        public boolean isConfigured() { return configured; }
        public void setConfigured(boolean configured) { this.configured = configured; }
        public String getLastGeneratedCycleKey() { return lastGeneratedCycleKey; }
        public void setLastGeneratedCycleKey(String lastGeneratedCycleKey) { this.lastGeneratedCycleKey = lastGeneratedCycleKey; }
    }

    public static class NotificationPreferences {
        private boolean permissionGranted = false;
        private boolean dailyReminders = true;
        private boolean missionDeadlines = true;
        private boolean streakAlerts = true;
        private boolean weeklyReports = true;
        private boolean levelUpEvents = true;
        private boolean achievementUnlocks = true;
        private boolean workoutReminders = true;
        private boolean scheduleRemindersEnabled = true;
        private boolean examPrepRemindersEnabled = true;
        private boolean aiMentorRemindersEnabled = true;
        private boolean quietHoursEnabled = false;
        private String quietHoursStart = "22:00";
        private String quietHoursEnd = "04:00";
        private String timezone = "Asia/Kolkata";
        private String dailyReminderTime = "08:00";

        public boolean isPermissionGranted() { return permissionGranted; }
        public void setPermissionGranted(boolean permissionGranted) { this.permissionGranted = permissionGranted; }
        public boolean isDailyReminders() { return dailyReminders; }
        public void setDailyReminders(boolean dailyReminders) { this.dailyReminders = dailyReminders; }
        public boolean isMissionDeadlines() { return missionDeadlines; }
        public void setMissionDeadlines(boolean missionDeadlines) { this.missionDeadlines = missionDeadlines; }
        public boolean isStreakAlerts() { return streakAlerts; }
        public void setStreakAlerts(boolean streakAlerts) { this.streakAlerts = streakAlerts; }
        public boolean isWeeklyReports() { return weeklyReports; }
        public void setWeeklyReports(boolean weeklyReports) { this.weeklyReports = weeklyReports; }
        public boolean isLevelUpEvents() { return levelUpEvents; }
        public void setLevelUpEvents(boolean levelUpEvents) { this.levelUpEvents = levelUpEvents; }
        public boolean isAchievementUnlocks() { return achievementUnlocks; }
        public void setAchievementUnlocks(boolean achievementUnlocks) { this.achievementUnlocks = achievementUnlocks; }
        public boolean isWorkoutReminders() { return workoutReminders; }
        public void setWorkoutReminders(boolean workoutReminders) { this.workoutReminders = workoutReminders; }
        public String getDailyReminderTime() { return dailyReminderTime; }
        public void setDailyReminderTime(String dailyReminderTime) { this.dailyReminderTime = dailyReminderTime; }
        public boolean isScheduleRemindersEnabled() { return scheduleRemindersEnabled; }
        public void setScheduleRemindersEnabled(boolean scheduleRemindersEnabled) { this.scheduleRemindersEnabled = scheduleRemindersEnabled; }
        public boolean isExamPrepRemindersEnabled() { return examPrepRemindersEnabled; }
        public void setExamPrepRemindersEnabled(boolean examPrepRemindersEnabled) { this.examPrepRemindersEnabled = examPrepRemindersEnabled; }
        public boolean isAiMentorRemindersEnabled() { return aiMentorRemindersEnabled; }
        public void setAiMentorRemindersEnabled(boolean aiMentorRemindersEnabled) { this.aiMentorRemindersEnabled = aiMentorRemindersEnabled; }
        public boolean isQuietHoursEnabled() { return quietHoursEnabled; }
        public void setQuietHoursEnabled(boolean quietHoursEnabled) { this.quietHoursEnabled = quietHoursEnabled; }
        public String getQuietHoursStart() { return quietHoursStart; }
        public void setQuietHoursStart(String quietHoursStart) { this.quietHoursStart = quietHoursStart; }
        public String getQuietHoursEnd() { return quietHoursEnd; }
        public void setQuietHoursEnd(String quietHoursEnd) { this.quietHoursEnd = quietHoursEnd; }
        public String getTimezone() { return timezone; }
        public void setTimezone(String timezone) { this.timezone = timezone; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getRefreshTokenHash() { return refreshTokenHash; }
    public void setRefreshTokenHash(String refreshTokenHash) { this.refreshTokenHash = refreshTokenHash; }
    public Instant getRefreshTokenExpiresAt() { return refreshTokenExpiresAt; }
    public void setRefreshTokenExpiresAt(Instant refreshTokenExpiresAt) { this.refreshTokenExpiresAt = refreshTokenExpiresAt; }
    public String getPasswordResetTokenHash() { return passwordResetTokenHash; }
    public void setPasswordResetTokenHash(String passwordResetTokenHash) { this.passwordResetTokenHash = passwordResetTokenHash; }
    public Instant getPasswordResetExpiresAt() { return passwordResetExpiresAt; }
    public void setPasswordResetExpiresAt(Instant passwordResetExpiresAt) { this.passwordResetExpiresAt = passwordResetExpiresAt; }
    public boolean isOnboardingCompleted() { return onboardingCompleted; }
    public void setOnboardingCompleted(boolean onboardingCompleted) { this.onboardingCompleted = onboardingCompleted; }
    public NotificationPreferences getNotificationPreferences() { return notificationPreferences; }
    public void setNotificationPreferences(NotificationPreferences notificationPreferences) { this.notificationPreferences = notificationPreferences; }
    public QuestPreferences getQuestPreferences() { return questPreferences; }
    public void setQuestPreferences(QuestPreferences questPreferences) { this.questPreferences = questPreferences; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
