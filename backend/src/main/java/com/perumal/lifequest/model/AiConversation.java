package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "ai_conversations")
@CompoundIndex(name = "user_conv_updated_idx", def = "{'userId': 1, 'updatedAt': -1}")
public class AiConversation {
    @Id
    private String id;

    private String userId;
    private String title;
    private Enums.AiLearningMode learningMode = Enums.AiLearningMode.GENERAL_GM;
    private Instant createdAt;
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Enums.AiLearningMode getLearningMode() { return learningMode; }
    public void setLearningMode(Enums.AiLearningMode learningMode) { this.learningMode = learningMode; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
