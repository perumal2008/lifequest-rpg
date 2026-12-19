package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Document(collection = "reading_quest_configs")
public class ReadingQuestConfig {
    @Id
    private String id = "global";

    private Map<String, Long> rewardTable = new LinkedHashMap<>();
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Map<String, Long> getRewardTable() { return rewardTable; }
    public void setRewardTable(Map<String, Long> rewardTable) { this.rewardTable = rewardTable; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
