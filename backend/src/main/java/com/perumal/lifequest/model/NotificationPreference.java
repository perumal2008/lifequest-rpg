package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "notification_preferences")
public class NotificationPreference {
    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;

    private String timezone = "Asia/Kolkata";
    private boolean scheduleRemindersEnabled = true;
    private boolean inAppEnabled = true;
    private boolean browserNotificationsEnabled = false;
    private boolean mealHydrationReminders = true;
    private boolean sleepReminderEnabled = true;
    private int defaultOffsetMinutes = 0;
    private String permissionStatus = "default";
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public boolean isScheduleRemindersEnabled() { return scheduleRemindersEnabled; }
    public void setScheduleRemindersEnabled(boolean scheduleRemindersEnabled) { this.scheduleRemindersEnabled = scheduleRemindersEnabled; }
    public boolean isInAppEnabled() { return inAppEnabled; }
    public void setInAppEnabled(boolean inAppEnabled) { this.inAppEnabled = inAppEnabled; }
    public boolean isBrowserNotificationsEnabled() { return browserNotificationsEnabled; }
    public void setBrowserNotificationsEnabled(boolean browserNotificationsEnabled) { this.browserNotificationsEnabled = browserNotificationsEnabled; }
    public boolean isMealHydrationReminders() { return mealHydrationReminders; }
    public void setMealHydrationReminders(boolean mealHydrationReminders) { this.mealHydrationReminders = mealHydrationReminders; }
    public boolean isSleepReminderEnabled() { return sleepReminderEnabled; }
    public void setSleepReminderEnabled(boolean sleepReminderEnabled) { this.sleepReminderEnabled = sleepReminderEnabled; }
    public int getDefaultOffsetMinutes() { return defaultOffsetMinutes; }
    public void setDefaultOffsetMinutes(int defaultOffsetMinutes) { this.defaultOffsetMinutes = defaultOffsetMinutes; }
    public String getPermissionStatus() { return permissionStatus; }
    public void setPermissionStatus(String permissionStatus) { this.permissionStatus = permissionStatus; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
