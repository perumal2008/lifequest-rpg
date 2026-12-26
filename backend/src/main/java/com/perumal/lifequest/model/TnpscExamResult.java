package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Document(collection = "tnpsc_exam_results")
public class TnpscExamResult {

    @Id
    private String id;
    @Indexed(unique = true)
    private String sessionId;
    @Indexed
    private String userId;
    private String examGroup;
    private String title;
    private String mode;

    private int totalQuestions;
    private int correctCount;
    private int incorrectCount;
    private int unansweredCount;
    private double totalMarks;
    private double accuracyPercent;
    private long timeSpentSeconds;

    private Map<String, Map<String, Object>> subjectBreakdown = new LinkedHashMap<>();
    private Map<String, Map<String, Object>> topicBreakdown = new LinkedHashMap<>();
    private List<Map<String, Object>> reviewItems = new ArrayList<>();
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getExamGroup() { return examGroup; }
    public void setExamGroup(String examGroup) { this.examGroup = examGroup; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }
    public int getCorrectCount() { return correctCount; }
    public void setCorrectCount(int correctCount) { this.correctCount = correctCount; }
    public int getIncorrectCount() { return incorrectCount; }
    public void setIncorrectCount(int incorrectCount) { this.incorrectCount = incorrectCount; }
    public int getUnansweredCount() { return unansweredCount; }
    public void setUnansweredCount(int unansweredCount) { this.unansweredCount = unansweredCount; }
    public double getTotalMarks() { return totalMarks; }
    public void setTotalMarks(double totalMarks) { this.totalMarks = totalMarks; }
    public double getAccuracyPercent() { return accuracyPercent; }
    public void setAccuracyPercent(double accuracyPercent) { this.accuracyPercent = accuracyPercent; }
    public long getTimeSpentSeconds() { return timeSpentSeconds; }
    public void setTimeSpentSeconds(long timeSpentSeconds) { this.timeSpentSeconds = timeSpentSeconds; }
    public Map<String, Map<String, Object>> getSubjectBreakdown() { return subjectBreakdown; }
    public void setSubjectBreakdown(Map<String, Map<String, Object>> subjectBreakdown) { this.subjectBreakdown = subjectBreakdown != null ? subjectBreakdown : new LinkedHashMap<>(); }
    public Map<String, Map<String, Object>> getTopicBreakdown() { return topicBreakdown; }
    public void setTopicBreakdown(Map<String, Map<String, Object>> topicBreakdown) { this.topicBreakdown = topicBreakdown != null ? topicBreakdown : new LinkedHashMap<>(); }
    public List<Map<String, Object>> getReviewItems() { return reviewItems; }
    public void setReviewItems(List<Map<String, Object>> reviewItems) { this.reviewItems = reviewItems != null ? reviewItems : new ArrayList<>(); }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
