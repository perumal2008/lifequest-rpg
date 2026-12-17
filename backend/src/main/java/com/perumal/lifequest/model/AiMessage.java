package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

@Document(collection = "ai_messages")
@CompoundIndex(name = "conv_msg_time_idx", def = "{'conversationId': 1, 'createdAt': 1}")
public class AiMessage {
    @Id
    private String id;

    private String conversationId;
    private String userId;
    private String role; // USER, ASSISTANT
    private String content;
    private String commandExecuted;
    private String providerUsed;
    private Map<String, Object> structuredPayload;
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getConversationId() { return conversationId; }
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getCommandExecuted() { return commandExecuted; }
    public void setCommandExecuted(String commandExecuted) { this.commandExecuted = commandExecuted; }
    public String getProviderUsed() { return providerUsed; }
    public void setProviderUsed(String providerUsed) { this.providerUsed = providerUsed; }
    public Map<String, Object> getStructuredPayload() { return structuredPayload; }
    public void setStructuredPayload(Map<String, Object> structuredPayload) { this.structuredPayload = structuredPayload; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
