package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Document(collection = "skills")
public class SkillCatalog {
    @Id
    private String id;

    @Indexed(unique = true)
    private String code;

    private Enums.SkillTreeCategory treeCategory;
    private String name;
    private String description;
    private int tier = 1;
    private List<String> prerequisites = new ArrayList<>();
    private List<String> learningMilestones = new ArrayList<>();
    private String practicalChallenge;
    private String assessmentQuestion;
    private String assessmentCriteria;
    private long xpReward = 35L;
    private Enums.AttributeKey targetAttribute;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public Enums.SkillTreeCategory getTreeCategory() { return treeCategory; }
    public void setTreeCategory(Enums.SkillTreeCategory treeCategory) { this.treeCategory = treeCategory; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getTier() { return tier; }
    public void setTier(int tier) { this.tier = tier; }
    public List<String> getPrerequisites() { return prerequisites; }
    public void setPrerequisites(List<String> prerequisites) { this.prerequisites = prerequisites; }
    public List<String> getLearningMilestones() { return learningMilestones; }
    public void setLearningMilestones(List<String> learningMilestones) { this.learningMilestones = learningMilestones; }
    public String getPracticalChallenge() { return practicalChallenge; }
    public void setPracticalChallenge(String practicalChallenge) { this.practicalChallenge = practicalChallenge; }
    public String getAssessmentQuestion() { return assessmentQuestion; }
    public void setAssessmentQuestion(String assessmentQuestion) { this.assessmentQuestion = assessmentQuestion; }
    public String getAssessmentCriteria() { return assessmentCriteria; }
    public void setAssessmentCriteria(String assessmentCriteria) { this.assessmentCriteria = assessmentCriteria; }
    public long getXpReward() { return xpReward; }
    public void setXpReward(long xpReward) { this.xpReward = xpReward; }
    public Enums.AttributeKey getTargetAttribute() { return targetAttribute; }
    public void setTargetAttribute(Enums.AttributeKey targetAttribute) { this.targetAttribute = targetAttribute; }
}
