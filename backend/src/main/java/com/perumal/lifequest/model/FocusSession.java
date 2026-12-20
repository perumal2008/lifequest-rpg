package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "focus_sessions")
@CompoundIndex(name = "focus_user_started", def = "{'userId': 1, 'startedAt': -1}")
public class FocusSession {
    @Id
    private String id;

    private String userId;
    private String activityId;
    /** YYYY-MM-DD in Asia/Kolkata */
    private String sessionDate;
    /** POMODORO_25, SHORT_BREAK_5, FOCUS_30, MEDITATION_10, CUSTOM */
    private String mode = "POMODORO_25";
    private int plannedMinutes = 25;
    private int actualMinutes = 0;
    /** COMPLETED, CANCELLED */
    private String status = "COMPLETED";
    private String topic;
    private String notes;
    private long xpAwarded = 0L;
    private String rewardTransactionUid;
    private Instant startedAt;
    private Instant completedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getActivityId() { return activityId; }
    public void setActivityId(String activityId) { this.activityId = activityId; }
    public String getSessionDate() { return sessionDate; }
    public void setSessionDate(String sessionDate) { this.sessionDate = sessionDate; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public int getPlannedMinutes() { return plannedMinutes; }
    public void setPlannedMinutes(int plannedMinutes) { this.plannedMinutes = plannedMinutes; }
    public int getActualMinutes() { return actualMinutes; }
    public void setActualMinutes(int actualMinutes) { this.actualMinutes = actualMinutes; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public long getXpAwarded() { return xpAwarded; }
    public void setXpAwarded(long xpAwarded) { this.xpAwarded = xpAwarded; }
    public String getRewardTransactionUid() { return rewardTransactionUid; }
    public void setRewardTransactionUid(String rewardTransactionUid) { this.rewardTransactionUid = rewardTransactionUid; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}
