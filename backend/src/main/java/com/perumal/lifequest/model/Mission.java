package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "missions")
@CompoundIndex(name = "user_status_cat_idx", def = "{'userId': 1, 'status': 1, 'category': 1}")
public class Mission {
    @Id
    private String id;

    private String userId;
    private String title;
    private Enums.MissionCategory category;
    private String description;
    private Enums.MissionDifficulty difficulty;
    private String objective;
    private List<String> requiredTasks = new ArrayList<>();
    private Integer expectedDurationMinutes;
    private long xpReward;
    private Enums.ActivityCategory activityCategory;
    private Enums.AttributeKey targetAttribute;
    private Enums.SkillTreeCategory skillTreeCategory;
    private String skillCode;
    private String completionCriteria;
    private String evidenceRequirements;
    private Instant dueDate;
    private Enums.MissionStatus status = Enums.MissionStatus.AVAILABLE;
    private Instant completionTimestamp;
    private boolean aiGenerated = false;
    private String aiRationale;
    private String cycleDateKey;
    private Instant createdAt;
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Enums.MissionCategory getCategory() { return category; }
    public void setCategory(Enums.MissionCategory category) { this.category = category; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Enums.MissionDifficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Enums.MissionDifficulty difficulty) { this.difficulty = difficulty; }
    public String getObjective() { return objective; }
    public void setObjective(String objective) { this.objective = objective; }
    public List<String> getRequiredTasks() { return requiredTasks; }
    public void setRequiredTasks(List<String> requiredTasks) { this.requiredTasks = requiredTasks; }
    public Integer getExpectedDurationMinutes() { return expectedDurationMinutes; }
    public void setExpectedDurationMinutes(Integer expectedDurationMinutes) { this.expectedDurationMinutes = expectedDurationMinutes; }
    public long getXpReward() { return xpReward; }
    public void setXpReward(long xpReward) { this.xpReward = xpReward; }
    public Enums.ActivityCategory getActivityCategory() { return activityCategory; }
    public void setActivityCategory(Enums.ActivityCategory activityCategory) { this.activityCategory = activityCategory; }
    public Enums.AttributeKey getTargetAttribute() { return targetAttribute; }
    public void setTargetAttribute(Enums.AttributeKey targetAttribute) { this.targetAttribute = targetAttribute; }
    public Enums.SkillTreeCategory getSkillTreeCategory() { return skillTreeCategory; }
    public void setSkillTreeCategory(Enums.SkillTreeCategory skillTreeCategory) { this.skillTreeCategory = skillTreeCategory; }
    public String getSkillCode() { return skillCode; }
    public void setSkillCode(String skillCode) { this.skillCode = skillCode; }
    public String getCompletionCriteria() { return completionCriteria; }
    public void setCompletionCriteria(String completionCriteria) { this.completionCriteria = completionCriteria; }
    public String getEvidenceRequirements() { return evidenceRequirements; }
    public void setEvidenceRequirements(String evidenceRequirements) { this.evidenceRequirements = evidenceRequirements; }
    public Instant getDueDate() { return dueDate; }
    public void setDueDate(Instant dueDate) { this.dueDate = dueDate; }
    public Enums.MissionStatus getStatus() { return status; }
    public void setStatus(Enums.MissionStatus status) { this.status = status; }
    public Instant getCompletionTimestamp() { return completionTimestamp; }
    public void setCompletionTimestamp(Instant completionTimestamp) { this.completionTimestamp = completionTimestamp; }
    public boolean isAiGenerated() { return aiGenerated; }
    public void setAiGenerated(boolean aiGenerated) { this.aiGenerated = aiGenerated; }
    public String getAiRationale() { return aiRationale; }
    public void setAiRationale(String aiRationale) { this.aiRationale = aiRationale; }
    public String getCycleDateKey() { return cycleDateKey; }
    public void setCycleDateKey(String cycleDateKey) { this.cycleDateKey = cycleDateKey; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
