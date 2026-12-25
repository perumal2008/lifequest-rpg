package com.perumal.lifequest.model;

import java.util.ArrayList;
import java.util.List;

public class SkillBranch {
    private String branchId;
    private String name;
    private String description;
    private int orderIndex;
    private List<SkillNode> nodes = new ArrayList<>();

    public String getBranchId() { return branchId; }
    public void setBranchId(String branchId) { this.branchId = branchId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getOrderIndex() { return orderIndex; }
    public void setOrderIndex(int orderIndex) { this.orderIndex = orderIndex; }
    public List<SkillNode> getNodes() { return nodes; }
    public void setNodes(List<SkillNode> nodes) { this.nodes = nodes != null ? nodes : new ArrayList<>(); }
}
