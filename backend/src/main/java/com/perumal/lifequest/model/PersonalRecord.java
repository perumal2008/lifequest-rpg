package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "personal_records")
@CompoundIndex(name = "user_pr_exercise_unique", def = "{'userId': 1, 'exerciseKey': 1}", unique = true)
public class PersonalRecord {
    @Id
    private String id;

    private String userId;
    private String exerciseKey;
    private String exerciseName;
    private String unit = "reps";
    private double bestValue;
    private Double previousValue;
    private Instant achievedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getExerciseKey() { return exerciseKey; }
    public void setExerciseKey(String exerciseKey) { this.exerciseKey = exerciseKey; }
    public String getExerciseName() { return exerciseName; }
    public void setExerciseName(String exerciseName) { this.exerciseName = exerciseName; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public double getBestValue() { return bestValue; }
    public void setBestValue(double bestValue) { this.bestValue = bestValue; }
    public Double getPreviousValue() { return previousValue; }
    public void setPreviousValue(Double previousValue) { this.previousValue = previousValue; }
    public Instant getAchievedAt() { return achievedAt; }
    public void setAchievedAt(Instant achievedAt) { this.achievedAt = achievedAt; }
}
