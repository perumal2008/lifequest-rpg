package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "daily_logs")
@CompoundIndex(name = "user_date_unique", def = "{'userId': 1, 'logDate': 1}", unique = true)
public class DailyLog {
    @Id
    private String id;

    private String userId;
    private LocalDate logDate;
    private Instant dayStartedAt;
    private Instant dayEndedAt;
    private long dailyXpTarget = 80L;
    private long xpEarned = 0L;
    private List<String> generatedMissionIds = new ArrayList<>();
    private List<String> completedMissionIds = new ArrayList<>();
    private List<String> missedMissionIds = new ArrayList<>();
    private Integer productivityRating;
    private String summaryNotes;
    private List<String> improvementSuggestions = new ArrayList<>();
    private List<String> tomorrowPriorities = new ArrayList<>();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public LocalDate getLogDate() { return logDate; }
    public void setLogDate(LocalDate logDate) { this.logDate = logDate; }
    public Instant getDayStartedAt() { return dayStartedAt; }
    public void setDayStartedAt(Instant dayStartedAt) { this.dayStartedAt = dayStartedAt; }
    public Instant getDayEndedAt() { return dayEndedAt; }
    public void setDayEndedAt(Instant dayEndedAt) { this.dayEndedAt = dayEndedAt; }
    public long getDailyXpTarget() { return dailyXpTarget; }
    public void setDailyXpTarget(long dailyXpTarget) { this.dailyXpTarget = dailyXpTarget; }
    public long getXpEarned() { return xpEarned; }
    public void setXpEarned(long xpEarned) { this.xpEarned = xpEarned; }
    public List<String> getGeneratedMissionIds() { return generatedMissionIds; }
    public void setGeneratedMissionIds(List<String> generatedMissionIds) { this.generatedMissionIds = generatedMissionIds; }
    public List<String> getCompletedMissionIds() { return completedMissionIds; }
    public void setCompletedMissionIds(List<String> completedMissionIds) { this.completedMissionIds = completedMissionIds; }
    public List<String> getMissedMissionIds() { return missedMissionIds; }
    public void setMissedMissionIds(List<String> missedMissionIds) { this.missedMissionIds = missedMissionIds; }
    public Integer getProductivityRating() { return productivityRating; }
    public void setProductivityRating(Integer productivityRating) { this.productivityRating = productivityRating; }
    public String getSummaryNotes() { return summaryNotes; }
    public void setSummaryNotes(String summaryNotes) { this.summaryNotes = summaryNotes; }
    public List<String> getImprovementSuggestions() { return improvementSuggestions; }
    public void setImprovementSuggestions(List<String> improvementSuggestions) { this.improvementSuggestions = improvementSuggestions; }
    public List<String> getTomorrowPriorities() { return tomorrowPriorities; }
    public void setTomorrowPriorities(List<String> tomorrowPriorities) { this.tomorrowPriorities = tomorrowPriorities; }
}
