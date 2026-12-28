package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "attributes")
@CompoundIndex(name = "user_attr_unique", def = "{'userId': 1, 'attributeKey': 1}", unique = true)
public class CharacterAttribute {
    @Id
    private String id;

    private String userId;
    private Enums.AttributeKey attributeKey;
    private String displayName;
    private Integer currentScore; // null represents UNKNOWN
    private Integer previousScore;
    private Enums.AttributeStatus status = Enums.AttributeStatus.UNKNOWN;
    private List<String> evidence = new ArrayList<>();
    private Instant assessmentDate;
    private String assessmentMethod = "UNASSESSED";
    private List<AttributeDelta> improvementHistory = new ArrayList<>();
    private String currentWeakness = "UNKNOWN — needs baseline evidence";
    private List<String> improvementMissions = new ArrayList<>();
    private String nextMilestone = "Submit initial practical assessment or project evidence";
    private PendingAiRecommendation pendingAiRecommendation;
    private boolean deleted = false;
    private Instant deletedAt;
    private long attributeXp = 0L;

    public static class AttributeDelta {
        private Integer fromScore;
        private Integer toScore;
        private String reason;
        private String evidence;
        private String method;
        private Instant assessedAt;

        public Integer getFromScore() { return fromScore; }
        public void setFromScore(Integer fromScore) { this.fromScore = fromScore; }
        public Integer getToScore() { return toScore; }
        public void setToScore(Integer toScore) { this.toScore = toScore; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getEvidence() { return evidence; }
        public void setEvidence(String evidence) { this.evidence = evidence; }
        public String getMethod() { return method; }
        public void setMethod(String method) { this.method = method; }
        public Instant getAssessedAt() { return assessedAt; }
        public void setAssessedAt(Instant assessedAt) { this.assessedAt = assessedAt; }
    }

    public static class PendingAiRecommendation {
        private Integer recommendedScore;
        private String reason;
        private String requiredEvidence;
        private Instant proposedAt;

        public Integer getRecommendedScore() { return recommendedScore; }
        public void setRecommendedScore(Integer recommendedScore) { this.recommendedScore = recommendedScore; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getRequiredEvidence() { return requiredEvidence; }
        public void setRequiredEvidence(String requiredEvidence) { this.requiredEvidence = requiredEvidence; }
        public Instant getProposedAt() { return proposedAt; }
        public void setProposedAt(Instant proposedAt) { this.proposedAt = proposedAt; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public Enums.AttributeKey getAttributeKey() { return attributeKey; }
    public void setAttributeKey(Enums.AttributeKey attributeKey) { this.attributeKey = attributeKey; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public Integer getCurrentScore() { return currentScore; }
    public void setCurrentScore(Integer currentScore) { this.currentScore = currentScore; }
    public Integer getPreviousScore() { return previousScore; }
    public void setPreviousScore(Integer previousScore) { this.previousScore = previousScore; }
    public Enums.AttributeStatus getStatus() { return status; }
    public void setStatus(Enums.AttributeStatus status) { this.status = status; }
    public List<String> getEvidence() { return evidence; }
    public void setEvidence(List<String> evidence) { this.evidence = evidence; }
    public Instant getAssessmentDate() { return assessmentDate; }
    public void setAssessmentDate(Instant assessmentDate) { this.assessmentDate = assessmentDate; }
    public String getAssessmentMethod() { return assessmentMethod; }
    public void setAssessmentMethod(String assessmentMethod) { this.assessmentMethod = assessmentMethod; }
    public List<AttributeDelta> getImprovementHistory() { return improvementHistory; }
    public void setImprovementHistory(List<AttributeDelta> improvementHistory) { this.improvementHistory = improvementHistory; }
    public String getCurrentWeakness() { return currentWeakness; }
    public void setCurrentWeakness(String currentWeakness) { this.currentWeakness = currentWeakness; }
    public List<String> getImprovementMissions() { return improvementMissions; }
    public void setImprovementMissions(List<String> improvementMissions) { this.improvementMissions = improvementMissions; }
    public String getNextMilestone() { return nextMilestone; }
    public void setNextMilestone(String nextMilestone) { this.nextMilestone = nextMilestone; }
    public PendingAiRecommendation getPendingAiRecommendation() { return pendingAiRecommendation; }
    public void setPendingAiRecommendation(PendingAiRecommendation pendingAiRecommendation) { this.pendingAiRecommendation = pendingAiRecommendation; }
    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
    public long getAttributeXp() { return attributeXp; }
    public void setAttributeXp(long attributeXp) { this.attributeXp = attributeXp; }

    public int getAttributeLevel() {
        int scoreLv = currentScore != null ? Math.max(1, (currentScore / 10) + 1) : 1;
        int xpLv = 1 + (int) (Math.max(0L, attributeXp) / 100L);
        return Math.max(scoreLv, xpLv);
    }

    public String getAttributeRank() {
        if (currentScore == null && attributeXp <= 0) return "UNASSESSED";
        int lv = getAttributeLevel();
        if (lv >= 10) return "S-Rank";
        if (lv >= 8) return "A-Rank";
        if (lv >= 6) return "B-Rank";
        if (lv >= 4) return "C-Rank";
        if (lv >= 2) return "D-Rank";
        return "E-Rank";
    }
}
