package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "xp_transactions")
@CompoundIndexes({
        @CompoundIndex(name = "user_time_idx", def = "{'userId': 1, 'completionTimestamp': -1}"),
        @CompoundIndex(name = "user_sync_partial_unique", def = "{'userId': 1, 'clientSyncId': 1}", unique = true, partialFilter = "{'clientSyncId': {'$type': 'string'}}")
})
public class XpTransaction {
    @Id
    private String id;

    private String userId;
    private String missionId;
    private String activityId;
    private Enums.ActivityCategory activityCategory;
    private long xpAmount;
    private String completionEvidence;
    private Instant completionTimestamp;
    private Enums.VerificationStatus verificationStatus = Enums.VerificationStatus.VERIFIED;

    @Indexed(unique = true)
    private String transactionUid;

    private String clientSyncId;
    private String note;
    private Long previousTotalXp;
    private Long newTotalXp;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getMissionId() { return missionId; }
    public void setMissionId(String missionId) { this.missionId = missionId; }
    public String getActivityId() { return activityId; }
    public void setActivityId(String activityId) { this.activityId = activityId; }
    public Enums.ActivityCategory getActivityCategory() { return activityCategory; }
    public void setActivityCategory(Enums.ActivityCategory activityCategory) { this.activityCategory = activityCategory; }
    public long getXpAmount() { return xpAmount; }
    public void setXpAmount(long xpAmount) { this.xpAmount = xpAmount; }
    public String getCompletionEvidence() { return completionEvidence; }
    public void setCompletionEvidence(String completionEvidence) { this.completionEvidence = completionEvidence; }
    public Instant getCompletionTimestamp() { return completionTimestamp; }
    public void setCompletionTimestamp(Instant completionTimestamp) { this.completionTimestamp = completionTimestamp; }
    public Enums.VerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(Enums.VerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }
    public String getTransactionUid() { return transactionUid; }
    public void setTransactionUid(String transactionUid) { this.transactionUid = transactionUid; }
    public String getClientSyncId() { return clientSyncId; }
    public void setClientSyncId(String clientSyncId) { this.clientSyncId = clientSyncId; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public Long getPreviousTotalXp() { return previousTotalXp; }
    public void setPreviousTotalXp(Long previousTotalXp) { this.previousTotalXp = previousTotalXp; }
    public Long getNewTotalXp() { return newTotalXp; }
    public void setNewTotalXp(Long newTotalXp) { this.newTotalXp = newTotalXp; }
}
