package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "skill_trees")
@CompoundIndexes({
    @CompoundIndex(name = "skill_tree_user_arch_idx", def = "{'userId': 1, 'archived': 1, 'updatedAt': -1}"),
    @CompoundIndex(name = "skill_tree_user_src_idx", def = "{'userId': 1, 'sourceCategory': 1}")
})
public class SkillTree {

    @Id
    private String id;
    private String userId;
    private String name;
    private String description;
    private String learningGoal;
    private String currentKnowledgeLevel = "BEGINNER";
    private String targetProficiencyLevel = "INTERMEDIATE";
    private String availableLearningTime = "45 min/day";
    private String preferredLearningStyle;

    /** AI_GENERATED, CUSTOM, PREDEFINED_COPY */
    private String sourceType = "CUSTOM";
    private String sourceCategory;
    private String providerUsed = "manual";
    private boolean aiGenerated = false;

    private List<SkillBranch> branches = new ArrayList<>();
    private List<String> projects = new ArrayList<>();
    private List<String> milestones = new ArrayList<>();

    private boolean archived = false;
    private Instant archivedAt;
    private Instant createdAt;
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getLearningGoal() { return learningGoal; }
    public void setLearningGoal(String learningGoal) { this.learningGoal = learningGoal; }
    public String getCurrentKnowledgeLevel() { return currentKnowledgeLevel; }
    public void setCurrentKnowledgeLevel(String currentKnowledgeLevel) { this.currentKnowledgeLevel = currentKnowledgeLevel; }
    public String getTargetProficiencyLevel() { return targetProficiencyLevel; }
    public void setTargetProficiencyLevel(String targetProficiencyLevel) { this.targetProficiencyLevel = targetProficiencyLevel; }
    public String getAvailableLearningTime() { return availableLearningTime; }
    public void setAvailableLearningTime(String availableLearningTime) { this.availableLearningTime = availableLearningTime; }
    public String getPreferredLearningStyle() { return preferredLearningStyle; }
    public void setPreferredLearningStyle(String preferredLearningStyle) { this.preferredLearningStyle = preferredLearningStyle; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public String getSourceCategory() { return sourceCategory; }
    public void setSourceCategory(String sourceCategory) { this.sourceCategory = sourceCategory; }
    public String getProviderUsed() { return providerUsed; }
    public void setProviderUsed(String providerUsed) { this.providerUsed = providerUsed; }
    public boolean isAiGenerated() { return aiGenerated; }
    public void setAiGenerated(boolean aiGenerated) { this.aiGenerated = aiGenerated; }
    public List<SkillBranch> getBranches() { return branches; }
    public void setBranches(List<SkillBranch> branches) { this.branches = branches != null ? branches : new ArrayList<>(); }
    public List<String> getProjects() { return projects; }
    public void setProjects(List<String> projects) { this.projects = projects != null ? projects : new ArrayList<>(); }
    public List<String> getMilestones() { return milestones; }
    public void setMilestones(List<String> milestones) { this.milestones = milestones != null ? milestones : new ArrayList<>(); }
    public boolean isArchived() { return archived; }
    public void setArchived(boolean archived) { this.archived = archived; }
    public Instant getArchivedAt() { return archivedAt; }
    public void setArchivedAt(Instant archivedAt) { this.archivedAt = archivedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
