package com.perumal.lifequest.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class SkillNode {
    private String nodeId;
    private String skillName;
    private String description;
    private String parentNodeId;
    private String branchId;
    /** BEGINNER, INTERMEDIATE, ADVANCED, EXPERT */
    private String difficulty = "BEGINNER";
    private String estimatedDuration = "45 min";
    private List<String> prerequisites = new ArrayList<>();
    private List<String> subskills = new ArrayList<>();
    private List<String> learningObjectives = new ArrayList<>();
    private List<String> recommendedResources = new ArrayList<>();
    private String practicalTask;
    private String completionCriteria;
    private long xpReward = 25L;
    private int currentProgress = 0;
    /** LOCKED, AVAILABLE, IN_PROGRESS, COMPLETED, MASTERED */
    private String status = "AVAILABLE";
    private boolean manualEdited = false;
    private Instant completedAt;
    private String completionEvidence;
    private String rewardTransactionUid;
    private String linkedMissionId;

    public String getNodeId() { return nodeId; }
    public void setNodeId(String nodeId) { this.nodeId = nodeId; }
    public String getSkillName() { return skillName; }
    public void setSkillName(String skillName) { this.skillName = skillName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getParentNodeId() { return parentNodeId; }
    public void setParentNodeId(String parentNodeId) { this.parentNodeId = parentNodeId; }
    public String getBranchId() { return branchId; }
    public void setBranchId(String branchId) { this.branchId = branchId; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public String getEstimatedDuration() { return estimatedDuration; }
    public void setEstimatedDuration(String estimatedDuration) { this.estimatedDuration = estimatedDuration; }
    public List<String> getPrerequisites() { return prerequisites; }
    public void setPrerequisites(List<String> prerequisites) { this.prerequisites = prerequisites != null ? prerequisites : new ArrayList<>(); }
    public List<String> getSubskills() { return subskills; }
    public void setSubskills(List<String> subskills) { this.subskills = subskills != null ? subskills : new ArrayList<>(); }
    public List<String> getLearningObjectives() { return learningObjectives; }
    public void setLearningObjectives(List<String> learningObjectives) { this.learningObjectives = learningObjectives != null ? learningObjectives : new ArrayList<>(); }
    public List<String> getRecommendedResources() { return recommendedResources; }
    public void setRecommendedResources(List<String> recommendedResources) { this.recommendedResources = recommendedResources != null ? recommendedResources : new ArrayList<>(); }
    public String getPracticalTask() { return practicalTask; }
    public void setPracticalTask(String practicalTask) { this.practicalTask = practicalTask; }
    public String getCompletionCriteria() { return completionCriteria; }
    public void setCompletionCriteria(String completionCriteria) { this.completionCriteria = completionCriteria; }
    public long getXpReward() { return xpReward; }
    public void setXpReward(long xpReward) { this.xpReward = xpReward; }
    public int getCurrentProgress() { return currentProgress; }
    public void setCurrentProgress(int currentProgress) { this.currentProgress = currentProgress; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isManualEdited() { return manualEdited; }
    public void setManualEdited(boolean manualEdited) { this.manualEdited = manualEdited; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public String getCompletionEvidence() { return completionEvidence; }
    public void setCompletionEvidence(String completionEvidence) { this.completionEvidence = completionEvidence; }
    public String getRewardTransactionUid() { return rewardTransactionUid; }
    public void setRewardTransactionUid(String rewardTransactionUid) { this.rewardTransactionUid = rewardTransactionUid; }
    public String getLinkedMissionId() { return linkedMissionId; }
    public void setLinkedMissionId(String linkedMissionId) { this.linkedMissionId = linkedMissionId; }
}
