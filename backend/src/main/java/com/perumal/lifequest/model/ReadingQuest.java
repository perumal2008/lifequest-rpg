package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "reading_quests")
@CompoundIndex(name = "user_quest_code_unique", def = "{'userId': 1, 'questCode': 1}", unique = true)
public class ReadingQuest {
    @Id
    private String id;

    private String userId;
    private String questCode;
    private String title;
    private String departmentOrExam;
    private String category;
    private String readingMaterial;
    private String officialReferenceNote;
    private int estimatedMinutes = 10;
    private long xpReward = 10L;
    private int progressPercent = 0;
    private String status = "NOT_STARTED";
    private boolean repeatable = false;
    private Instant startedAt;
    private Instant completedAt;
    private String completionNote;
    private String rewardTransactionUid;
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getQuestCode() { return questCode; }
    public void setQuestCode(String questCode) { this.questCode = questCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDepartmentOrExam() { return departmentOrExam; }
    public void setDepartmentOrExam(String departmentOrExam) { this.departmentOrExam = departmentOrExam; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getReadingMaterial() { return readingMaterial; }
    public void setReadingMaterial(String readingMaterial) { this.readingMaterial = readingMaterial; }
    public String getOfficialReferenceNote() { return officialReferenceNote; }
    public void setOfficialReferenceNote(String officialReferenceNote) { this.officialReferenceNote = officialReferenceNote; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public void setEstimatedMinutes(int estimatedMinutes) { this.estimatedMinutes = estimatedMinutes; }
    public long getXpReward() { return xpReward; }
    public void setXpReward(long xpReward) { this.xpReward = xpReward; }
    public int getProgressPercent() { return progressPercent; }
    public void setProgressPercent(int progressPercent) { this.progressPercent = progressPercent; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isRepeatable() { return repeatable; }
    public void setRepeatable(boolean repeatable) { this.repeatable = repeatable; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public String getCompletionNote() { return completionNote; }
    public void setCompletionNote(String completionNote) { this.completionNote = completionNote; }
    public String getRewardTransactionUid() { return rewardTransactionUid; }
    public void setRewardTransactionUid(String rewardTransactionUid) { this.rewardTransactionUid = rewardTransactionUid; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
