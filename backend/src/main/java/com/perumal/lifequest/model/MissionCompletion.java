package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "mission_completions")
@CompoundIndex(name = "user_mission_unique", def = "{'userId': 1, 'missionId': 1}", unique = true)
public class MissionCompletion {
    @Id
    private String id;

    private String userId;
    private String missionId;
    private String xpTransactionId;
    private String evidenceSubmitted;
    private String learningOutcome;
    private Integer durationMinutesSpent;
    private Instant completedAt;
    private String clientSyncId;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getMissionId() { return missionId; }
    public void setMissionId(String missionId) { this.missionId = missionId; }
    public String getXpTransactionId() { return xpTransactionId; }
    public void setXpTransactionId(String xpTransactionId) { this.xpTransactionId = xpTransactionId; }
    public String getEvidenceSubmitted() { return evidenceSubmitted; }
    public void setEvidenceSubmitted(String evidenceSubmitted) { this.evidenceSubmitted = evidenceSubmitted; }
    public String getLearningOutcome() { return learningOutcome; }
    public void setLearningOutcome(String learningOutcome) { this.learningOutcome = learningOutcome; }
    public Integer getDurationMinutesSpent() { return durationMinutesSpent; }
    public void setDurationMinutesSpent(Integer durationMinutesSpent) { this.durationMinutesSpent = durationMinutesSpent; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public String getClientSyncId() { return clientSyncId; }
    public void setClientSyncId(String clientSyncId) { this.clientSyncId = clientSyncId; }
}
