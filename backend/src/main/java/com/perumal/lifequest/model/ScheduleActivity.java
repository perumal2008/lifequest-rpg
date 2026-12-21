package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "schedule_activities")
@CompoundIndex(name = "sched_user_day_time", def = "{'userId': 1, 'dayGroup': 1, 'startTime': 1}")
public class ScheduleActivity {
    @Id
    private String id;

    private String userId;
    /** WEEKDAY (Mon-Fri), SATURDAY, or SUNDAY */
    private String dayGroup = "WEEKDAY";
    private String title;
    private String description;
    private String category = "CUSTOM";
    /** 24-hour HH:mm in Asia/Kolkata */
    private String startTime;
    /** 24-hour HH:mm in Asia/Kolkata (may be <= startTime for overnight sleep) */
    private String endTime;
    private long xpReward = 0L;
    private boolean enabled = true;
    private boolean primaryCommitment = false;
    private boolean flexibleSlot = false;
    private boolean editable = true;
    private boolean isDefaultSeed = false;
    private boolean trainingPlan = false;
    private String seedKey;
    private String parentActivityId;
    private String muscleGroupHint;

    private boolean notificationEnabled = true;
    private String notificationTitle;
    private String notificationMessage;
    /** Minutes relative to startTime (e.g., 0 = at start, -5 = 5 min early) */
    private int reminderOffsetMinutes = 0;
    private boolean endNotificationEnabled = false;
    private String endNotificationMessage;

    private List<String> checklistSteps = new ArrayList<>();
    private List<SubItem> subItems = new ArrayList<>();
    private Instant createdAt;
    private Instant updatedAt;

    public static class SubItem {
        private String key;
        private String title;
        private String category;
        private int durationMinutes;
        private long xpReward;
        private boolean enabled = true;

        public String getKey() { return key; }
        public void setKey(String key) { this.key = key; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public int getDurationMinutes() { return durationMinutes; }
        public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
        public long getXpReward() { return xpReward; }
        public void setXpReward(long xpReward) { this.xpReward = xpReward; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getDayGroup() { return dayGroup; }
    public void setDayGroup(String dayGroup) { this.dayGroup = dayGroup; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
    public long getXpReward() { return xpReward; }
    public void setXpReward(long xpReward) { this.xpReward = xpReward; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isPrimaryCommitment() { return primaryCommitment; }
    public void setPrimaryCommitment(boolean primaryCommitment) { this.primaryCommitment = primaryCommitment; }
    public boolean isFlexibleSlot() { return flexibleSlot; }
    public void setFlexibleSlot(boolean flexibleSlot) { this.flexibleSlot = flexibleSlot; }
    public boolean isEditable() { return editable; }
    public void setEditable(boolean editable) { this.editable = editable; }
    public boolean isDefaultSeed() { return isDefaultSeed; }
    public void setDefaultSeed(boolean defaultSeed) { isDefaultSeed = defaultSeed; }
    public boolean isTrainingPlan() { return trainingPlan; }
    public void setTrainingPlan(boolean trainingPlan) { this.trainingPlan = trainingPlan; }
    public String getSeedKey() { return seedKey; }
    public void setSeedKey(String seedKey) { this.seedKey = seedKey; }
    public String getParentActivityId() { return parentActivityId; }
    public void setParentActivityId(String parentActivityId) { this.parentActivityId = parentActivityId; }
    public String getMuscleGroupHint() { return muscleGroupHint; }
    public void setMuscleGroupHint(String muscleGroupHint) { this.muscleGroupHint = muscleGroupHint; }
    public boolean isNotificationEnabled() { return notificationEnabled; }
    public void setNotificationEnabled(boolean notificationEnabled) { this.notificationEnabled = notificationEnabled; }
    public String getNotificationTitle() { return notificationTitle; }
    public void setNotificationTitle(String notificationTitle) { this.notificationTitle = notificationTitle; }
    public String getNotificationMessage() { return notificationMessage; }
    public void setNotificationMessage(String notificationMessage) { this.notificationMessage = notificationMessage; }
    public int getReminderOffsetMinutes() { return reminderOffsetMinutes; }
    public void setReminderOffsetMinutes(int reminderOffsetMinutes) { this.reminderOffsetMinutes = reminderOffsetMinutes; }
    public boolean isEndNotificationEnabled() { return endNotificationEnabled; }
    public void setEndNotificationEnabled(boolean endNotificationEnabled) { this.endNotificationEnabled = endNotificationEnabled; }
    public String getEndNotificationMessage() { return endNotificationMessage; }
    public void setEndNotificationMessage(String endNotificationMessage) { this.endNotificationMessage = endNotificationMessage; }
    public List<String> getChecklistSteps() { return checklistSteps; }
    public void setChecklistSteps(List<String> checklistSteps) { this.checklistSteps = checklistSteps; }
    public List<SubItem> getSubItems() { return subItems; }
    public void setSubItems(List<SubItem> subItems) { this.subItems = subItems; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
