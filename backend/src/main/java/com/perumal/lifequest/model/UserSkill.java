package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "user_skills")
@CompoundIndex(name = "user_skill_unique", def = "{'userId': 1, 'skillCode': 1}", unique = true)
public class UserSkill {
    @Id
    private String id;

    private String userId;
    private String skillCode;
    private Enums.SkillStatus status = Enums.SkillStatus.LOCKED;
    private List<String> completedMilestones = new ArrayList<>();
    private String challengeSubmission;
    private String assessmentAnswer;
    private String completionEvidence;
    private Instant unlockedAt;
    private boolean deleted = false;
    private Instant deletedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getSkillCode() { return skillCode; }
    public void setSkillCode(String skillCode) { this.skillCode = skillCode; }
    public Enums.SkillStatus getStatus() { return status; }
    public void setStatus(Enums.SkillStatus status) { this.status = status; }
    public List<String> getCompletedMilestones() { return completedMilestones; }
    public void setCompletedMilestones(List<String> completedMilestones) { this.completedMilestones = completedMilestones; }
    public String getChallengeSubmission() { return challengeSubmission; }
    public void setChallengeSubmission(String challengeSubmission) { this.challengeSubmission = challengeSubmission; }
    public String getAssessmentAnswer() { return assessmentAnswer; }
    public void setAssessmentAnswer(String assessmentAnswer) { this.assessmentAnswer = assessmentAnswer; }
    public String getCompletionEvidence() { return completionEvidence; }
    public void setCompletionEvidence(String completionEvidence) { this.completionEvidence = completionEvidence; }
    public Instant getUnlockedAt() { return unlockedAt; }
    public void setUnlockedAt(Instant unlockedAt) { this.unlockedAt = unlockedAt; }
    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}
