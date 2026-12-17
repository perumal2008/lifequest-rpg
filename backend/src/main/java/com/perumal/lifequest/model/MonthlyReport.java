package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "monthly_reports")
@CompoundIndex(name = "user_month_unique", def = "{'userId': 1, 'monthKey': 1}", unique = true)
public class MonthlyReport {
    @Id
    private String id;

    private String userId;
    private String monthKey;
    private long xpEarned;
    private int levelsGained;
    private int skillsUnlocked;
    private int achievementsUnlocked;
    private int goalsCompleted;
    private int goalsMissed;
    private int workoutsCompleted;
    private List<String> attributeDeltas = new ArrayList<>();
    private String careerReadinessSummary;
    private String academicSummary;
    private String fitnessSummary;
    private List<String> nextMonthRoadmap = new ArrayList<>();
    private Instant generatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getMonthKey() { return monthKey; }
    public void setMonthKey(String monthKey) { this.monthKey = monthKey; }
    public long getXpEarned() { return xpEarned; }
    public void setXpEarned(long xpEarned) { this.xpEarned = xpEarned; }
    public int getLevelsGained() { return levelsGained; }
    public void setLevelsGained(int levelsGained) { this.levelsGained = levelsGained; }
    public int getSkillsUnlocked() { return skillsUnlocked; }
    public void setSkillsUnlocked(int skillsUnlocked) { this.skillsUnlocked = skillsUnlocked; }
    public int getAchievementsUnlocked() { return achievementsUnlocked; }
    public void setAchievementsUnlocked(int achievementsUnlocked) { this.achievementsUnlocked = achievementsUnlocked; }
    public int getGoalsCompleted() { return goalsCompleted; }
    public void setGoalsCompleted(int goalsCompleted) { this.goalsCompleted = goalsCompleted; }
    public int getGoalsMissed() { return goalsMissed; }
    public void setGoalsMissed(int goalsMissed) { this.goalsMissed = goalsMissed; }
    public int getWorkoutsCompleted() { return workoutsCompleted; }
    public void setWorkoutsCompleted(int workoutsCompleted) { this.workoutsCompleted = workoutsCompleted; }
    public List<String> getAttributeDeltas() { return attributeDeltas; }
    public void setAttributeDeltas(List<String> attributeDeltas) { this.attributeDeltas = attributeDeltas; }
    public String getCareerReadinessSummary() { return careerReadinessSummary; }
    public void setCareerReadinessSummary(String careerReadinessSummary) { this.careerReadinessSummary = careerReadinessSummary; }
    public String getAcademicSummary() { return academicSummary; }
    public void setAcademicSummary(String academicSummary) { this.academicSummary = academicSummary; }
    public String getFitnessSummary() { return fitnessSummary; }
    public void setFitnessSummary(String fitnessSummary) { this.fitnessSummary = fitnessSummary; }
    public List<String> getNextMonthRoadmap() { return nextMonthRoadmap; }
    public void setNextMonthRoadmap(List<String> nextMonthRoadmap) { this.nextMonthRoadmap = nextMonthRoadmap; }
    public Instant getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(Instant generatedAt) { this.generatedAt = generatedAt; }
}
