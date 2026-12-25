package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "skill_tree_history")
@CompoundIndex(name = "skill_tree_hist_user_idx", def = "{'userId': 1, 'recordedAt': -1}")
public class SkillTreeHistory {

    @Id
    private String id;
    private String userId;
    private String treeId;
    private String treeName;
    /** ARCHIVED, RESTORED, PERMANENTLY_DELETED, NODE_COMPLETED */
    private String eventType;
    private int branchCount;
    private int nodeCount;
    private int completedNodeCount;
    private List<String> completedNodeSummaries = new ArrayList<>();
    private String note;
    private Instant recordedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getTreeId() { return treeId; }
    public void setTreeId(String treeId) { this.treeId = treeId; }
    public String getTreeName() { return treeName; }
    public void setTreeName(String treeName) { this.treeName = treeName; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public int getBranchCount() { return branchCount; }
    public void setBranchCount(int branchCount) { this.branchCount = branchCount; }
    public int getNodeCount() { return nodeCount; }
    public void setNodeCount(int nodeCount) { this.nodeCount = nodeCount; }
    public int getCompletedNodeCount() { return completedNodeCount; }
    public void setCompletedNodeCount(int completedNodeCount) { this.completedNodeCount = completedNodeCount; }
    public List<String> getCompletedNodeSummaries() { return completedNodeSummaries; }
    public void setCompletedNodeSummaries(List<String> completedNodeSummaries) { this.completedNodeSummaries = completedNodeSummaries; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public Instant getRecordedAt() { return recordedAt; }
    public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
}
