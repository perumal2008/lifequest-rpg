package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "tnpsc_user_question_history")
@CompoundIndexes({
        @CompoundIndex(name = "tnpsc_uqh_user_qid_idx", def = "{'userId': 1, 'questionId': 1}", unique = true),
        @CompoundIndex(name = "tnpsc_uqh_user_served_idx", def = "{'userId': 1, 'lastServedAt': -1}")
})
public class UserQuestionHistory {

    @Id
    private String id;
    @Indexed
    private String userId;
    @Indexed
    private String questionId;
    private String contentFingerprint;
    private String semanticSignature;
    private String subject;
    private String topic;
    private String learningObjective;
    private Instant lastServedAt = Instant.now();
    private int attempts = 0;
    private int correctAttempts = 0;
    private Boolean lastCorrect;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getQuestionId() { return questionId; }
    public void setQuestionId(String questionId) { this.questionId = questionId; }
    public String getContentFingerprint() { return contentFingerprint; }
    public void setContentFingerprint(String contentFingerprint) { this.contentFingerprint = contentFingerprint; }
    public String getSemanticSignature() { return semanticSignature; }
    public void setSemanticSignature(String semanticSignature) { this.semanticSignature = semanticSignature; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getLearningObjective() { return learningObjective; }
    public void setLearningObjective(String learningObjective) { this.learningObjective = learningObjective; }
    public Instant getLastServedAt() { return lastServedAt; }
    public void setLastServedAt(Instant lastServedAt) { this.lastServedAt = lastServedAt; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public int getCorrectAttempts() { return correctAttempts; }
    public void setCorrectAttempts(int correctAttempts) { this.correctAttempts = correctAttempts; }
    public Boolean getLastCorrect() { return lastCorrect; }
    public void setLastCorrect(Boolean lastCorrect) { this.lastCorrect = lastCorrect; }
}
