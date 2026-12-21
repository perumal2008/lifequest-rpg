package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "personal_schedules")
public class PersonalSchedule {
    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;

    private String timezone = "Asia/Kolkata";
    private String scheduleProfile = "CUSTOM_BLANK";
    private boolean initialized = false;
    private int xpRewardPolicyVersion = 0;
    private boolean paused = false;
    private boolean healthyBufferHints = true;
    private boolean sleepWarningDismissed = false;
    private FocusSettings focusSettings = new FocusSettings();
    private Instant createdAt;
    private Instant updatedAt;

    public static class FocusSettings {
        private int focusMinutes = 25;
        private int breakMinutes = 5;
        private int altFocusMinutes = 30;

        public int getFocusMinutes() { return focusMinutes; }
        public void setFocusMinutes(int focusMinutes) { this.focusMinutes = focusMinutes; }
        public int getBreakMinutes() { return breakMinutes; }
        public void setBreakMinutes(int breakMinutes) { this.breakMinutes = breakMinutes; }
        public int getAltFocusMinutes() { return altFocusMinutes; }
        public void setAltFocusMinutes(int altFocusMinutes) { this.altFocusMinutes = altFocusMinutes; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public String getScheduleProfile() { return scheduleProfile; }
    public void setScheduleProfile(String scheduleProfile) { this.scheduleProfile = scheduleProfile; }
    public boolean isInitialized() { return initialized; }
    public void setInitialized(boolean initialized) { this.initialized = initialized; }
    public int getXpRewardPolicyVersion() { return xpRewardPolicyVersion; }
    public void setXpRewardPolicyVersion(int xpRewardPolicyVersion) { this.xpRewardPolicyVersion = xpRewardPolicyVersion; }
    public boolean isPaused() { return paused; }
    public void setPaused(boolean paused) { this.paused = paused; }
    public boolean isHealthyBufferHints() { return healthyBufferHints; }
    public void setHealthyBufferHints(boolean healthyBufferHints) { this.healthyBufferHints = healthyBufferHints; }
    public boolean isSleepWarningDismissed() { return sleepWarningDismissed; }
    public void setSleepWarningDismissed(boolean sleepWarningDismissed) { this.sleepWarningDismissed = sleepWarningDismissed; }
    public FocusSettings getFocusSettings() { return focusSettings; }
    public void setFocusSettings(FocusSettings focusSettings) { this.focusSettings = focusSettings; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
