package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "tnpsc_topic_performance")
@CompoundIndexes({
        @CompoundIndex(name = "tnpsc_tp_user_topic_idx", def = "{'userId': 1, 'examGroup': 1, 'subject': 1, 'topic': 1}", unique = true)
})
public class TopicPerformance {

    @Id
    private String id;
    @Indexed
    private String userId;
    private String examGroup;
    private String subject;
    private String unit;
    private String topic;
    private int attempts = 0;
    private int correctCount = 0;
    private int incorrectCount = 0;
    private double accuracyPercent = 0.0;
    private double weaknessScore = 0.0;
    private Instant lastAttemptedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getExamGroup() { return examGroup; }
    public void setExamGroup(String examGroup) { this.examGroup = examGroup; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public int getCorrectCount() { return correctCount; }
    public void setCorrectCount(int correctCount) { this.correctCount = correctCount; }
    public int getIncorrectCount() { return incorrectCount; }
    public void setIncorrectCount(int incorrectCount) { this.incorrectCount = incorrectCount; }
    public double getAccuracyPercent() { return accuracyPercent; }
    public void setAccuracyPercent(double accuracyPercent) { this.accuracyPercent = accuracyPercent; }
    public double getWeaknessScore() { return weaknessScore; }
    public void setWeaknessScore(double weaknessScore) { this.weaknessScore = weaknessScore; }
    public Instant getLastAttemptedAt() { return lastAttemptedAt; }
    public void setLastAttemptedAt(Instant lastAttemptedAt) { this.lastAttemptedAt = lastAttemptedAt; }
}
