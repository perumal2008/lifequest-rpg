package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "schedule_completions")
@CompoundIndexes({
        @CompoundIndex(name = "sched_comp_unique", def = "{'userId': 1, 'activityId': 1, 'occurrenceDate': 1}", unique = true),
        @CompoundIndex(name = "sched_comp_user_date", def = "{'userId': 1, 'occurrenceDate': 1}")
})
public class ScheduleCompletion {
    @Id
    private String id;

    private String userId;
    private String activityId;
    private String activityTitle;
    private String category;
    /** YYYY-MM-DD in Asia/Kolkata */
    private String occurrenceDate;
    /** IN_PROGRESS, COMPLETED, SKIPPED */
    private String status = "IN_PROGRESS";

    private Instant startedAt;
    private Instant completedAt;
    private Instant skippedAt;

    private Integer durationMinutes;
    private Integer breakMinutesTaken;
    private Integer practiceQuestionsSolved;
    private List<String> syllabusTopics = new ArrayList<>();
    private List<String> completedSubKeys = new ArrayList<>();
    private List<String> subRewardTxUids = new ArrayList<>();
    private String muscleGroup;
    private String notes;
    private long xpAwarded = 0L;
    private String rewardTransactionUid;
    private String rescheduledFromTime;
    private String rescheduledToTime;
    private Instant createdAt;
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getActivityId() { return activityId; }
    public void setActivityId(String activityId) { this.activityId = activityId; }
    public String getActivityTitle() { return activityTitle; }
    public void setActivityTitle(String activityTitle) { this.activityTitle = activityTitle; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getOccurrenceDate() { return occurrenceDate; }
    public void setOccurrenceDate(String occurrenceDate) { this.occurrenceDate = occurrenceDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public Instant getSkippedAt() { return skippedAt; }
    public void setSkippedAt(Instant skippedAt) { this.skippedAt = skippedAt; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public Integer getBreakMinutesTaken() { return breakMinutesTaken; }
    public void setBreakMinutesTaken(Integer breakMinutesTaken) { this.breakMinutesTaken = breakMinutesTaken; }
    public Integer getPracticeQuestionsSolved() { return practiceQuestionsSolved; }
    public void setPracticeQuestionsSolved(Integer practiceQuestionsSolved) { this.practiceQuestionsSolved = practiceQuestionsSolved; }
    public List<String> getSyllabusTopics() { return syllabusTopics; }
    public void setSyllabusTopics(List<String> syllabusTopics) { this.syllabusTopics = syllabusTopics; }
    public List<String> getCompletedSubKeys() { return completedSubKeys; }
    public void setCompletedSubKeys(List<String> completedSubKeys) { this.completedSubKeys = completedSubKeys; }
    public List<String> getSubRewardTxUids() { return subRewardTxUids; }
    public void setSubRewardTxUids(List<String> subRewardTxUids) { this.subRewardTxUids = subRewardTxUids; }
    public String getMuscleGroup() { return muscleGroup; }
    public void setMuscleGroup(String muscleGroup) { this.muscleGroup = muscleGroup; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public long getXpAwarded() { return xpAwarded; }
    public void setXpAwarded(long xpAwarded) { this.xpAwarded = xpAwarded; }
    public String getRewardTransactionUid() { return rewardTransactionUid; }
    public void setRewardTransactionUid(String rewardTransactionUid) { this.rewardTransactionUid = rewardTransactionUid; }
    public String getRescheduledFromTime() { return rescheduledFromTime; }
    public void setRescheduledFromTime(String rescheduledFromTime) { this.rescheduledFromTime = rescheduledFromTime; }
    public String getRescheduledToTime() { return rescheduledToTime; }
    public void setRescheduledToTime(String rescheduledToTime) { this.rescheduledToTime = rescheduledToTime; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
