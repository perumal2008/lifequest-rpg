package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Document(collection = "weekly_reports")
@CompoundIndex(name = "user_week_unique", def = "{'userId': 1, 'weekStartDate': 1}", unique = true)
public class WeeklyReport {
    @Id
    private String id;

    private String userId;
    private LocalDate weekStartDate;
    private LocalDate weekEndDate;
    private long xpEarned;
    private int missionsCompleted;
    private int missionsMissed;
    private double completionRate;
    private int consistencyDays;
    private int workoutsCompleted;
    private Map<String, Long> domainBreakdown = new LinkedHashMap<>();
    private String biggestImprovement;
    private String weakestArea;
    private String performanceRating;
    private List<String> nextWeekRecommendations = new ArrayList<>();
    private Instant generatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public LocalDate getWeekStartDate() { return weekStartDate; }
    public void setWeekStartDate(LocalDate weekStartDate) { this.weekStartDate = weekStartDate; }
    public LocalDate getWeekEndDate() { return weekEndDate; }
    public void setWeekEndDate(LocalDate weekEndDate) { this.weekEndDate = weekEndDate; }
    public long getXpEarned() { return xpEarned; }
    public void setXpEarned(long xpEarned) { this.xpEarned = xpEarned; }
    public int getMissionsCompleted() { return missionsCompleted; }
    public void setMissionsCompleted(int missionsCompleted) { this.missionsCompleted = missionsCompleted; }
    public int getMissionsMissed() { return missionsMissed; }
    public void setMissionsMissed(int missionsMissed) { this.missionsMissed = missionsMissed; }
    public double getCompletionRate() { return completionRate; }
    public void setCompletionRate(double completionRate) { this.completionRate = completionRate; }
    public int getConsistencyDays() { return consistencyDays; }
    public void setConsistencyDays(int consistencyDays) { this.consistencyDays = consistencyDays; }
    public int getWorkoutsCompleted() { return workoutsCompleted; }
    public void setWorkoutsCompleted(int workoutsCompleted) { this.workoutsCompleted = workoutsCompleted; }
    public Map<String, Long> getDomainBreakdown() { return domainBreakdown; }
    public void setDomainBreakdown(Map<String, Long> domainBreakdown) { this.domainBreakdown = domainBreakdown; }
    public String getBiggestImprovement() { return biggestImprovement; }
    public void setBiggestImprovement(String biggestImprovement) { this.biggestImprovement = biggestImprovement; }
    public String getWeakestArea() { return weakestArea; }
    public void setWeakestArea(String weakestArea) { this.weakestArea = weakestArea; }
    public String getPerformanceRating() { return performanceRating; }
    public void setPerformanceRating(String performanceRating) { this.performanceRating = performanceRating; }
    public List<String> getNextWeekRecommendations() { return nextWeekRecommendations; }
    public void setNextWeekRecommendations(List<String> nextWeekRecommendations) { this.nextWeekRecommendations = nextWeekRecommendations; }
    public Instant getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(Instant generatedAt) { this.generatedAt = generatedAt; }
}
