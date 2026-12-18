package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "physical_statuses")
public class PhysicalStatusRecord {

    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;

    // Optional real-world measurements (never auto-fabricated, never equates single metrics to health)
    private Double heightCm;
    private Double weightKg;
    private Double chestCm;
    private Double waistCm;
    private Integer restingHeartRate;
    private Integer dailySteps;
    private Double walkingDistanceKm;
    private Double runningDistanceKm;
    private Integer runningTimeMinutes;
    private Double sleepDurationHours;
    private Integer workoutFrequencyPerWeek;

    // Training readiness assessment
    private String trainingLevel = "BEGINNER";
    private String equipmentAvailable;
    private Integer daysAvailablePerWeek;
    private Integer preferredDurationMinutes;
    private String limitationsOrInjuries;
    private String notes;

    private List<ExercisePerformanceEntry> exerciseLogs = new ArrayList<>();
    private Instant updatedAt;

    public static class ExercisePerformanceEntry {
        private String id;
        private String exerciseName;
        private String category;
        private Integer sets;
        private Integer reps;
        private Double weightKg;
        private Integer durationMinutes;
        private Double distanceKm;
        private String difficulty;
        private boolean completed = true;
        private Instant recordedAt;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getExerciseName() { return exerciseName; }
        public void setExerciseName(String exerciseName) { this.exerciseName = exerciseName; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public Integer getSets() { return sets; }
        public void setSets(Integer sets) { this.sets = sets; }
        public Integer getReps() { return reps; }
        public void setReps(Integer reps) { this.reps = reps; }
        public Double getWeightKg() { return weightKg; }
        public void setWeightKg(Double weightKg) { this.weightKg = weightKg; }
        public Integer getDurationMinutes() { return durationMinutes; }
        public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
        public Double getDistanceKm() { return distanceKm; }
        public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }
        public String getDifficulty() { return difficulty; }
        public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
        public boolean isCompleted() { return completed; }
        public void setCompleted(boolean completed) { this.completed = completed; }
        public Instant getRecordedAt() { return recordedAt; }
        public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public Double getHeightCm() { return heightCm; }
    public void setHeightCm(Double heightCm) { this.heightCm = heightCm; }
    public Double getWeightKg() { return weightKg; }
    public void setWeightKg(Double weightKg) { this.weightKg = weightKg; }
    public Double getChestCm() { return chestCm; }
    public void setChestCm(Double chestCm) { this.chestCm = chestCm; }
    public Double getWaistCm() { return waistCm; }
    public void setWaistCm(Double waistCm) { this.waistCm = waistCm; }
    public Integer getRestingHeartRate() { return restingHeartRate; }
    public void setRestingHeartRate(Integer restingHeartRate) { this.restingHeartRate = restingHeartRate; }
    public Integer getDailySteps() { return dailySteps; }
    public void setDailySteps(Integer dailySteps) { this.dailySteps = dailySteps; }
    public Double getWalkingDistanceKm() { return walkingDistanceKm; }
    public void setWalkingDistanceKm(Double walkingDistanceKm) { this.walkingDistanceKm = walkingDistanceKm; }
    public Double getRunningDistanceKm() { return runningDistanceKm; }
    public void setRunningDistanceKm(Double runningDistanceKm) { this.runningDistanceKm = runningDistanceKm; }
    public Integer getRunningTimeMinutes() { return runningTimeMinutes; }
    public void setRunningTimeMinutes(Integer runningTimeMinutes) { this.runningTimeMinutes = runningTimeMinutes; }
    public Double getSleepDurationHours() { return sleepDurationHours; }
    public void setSleepDurationHours(Double sleepDurationHours) { this.sleepDurationHours = sleepDurationHours; }
    public Integer getWorkoutFrequencyPerWeek() { return workoutFrequencyPerWeek; }
    public void setWorkoutFrequencyPerWeek(Integer workoutFrequencyPerWeek) { this.workoutFrequencyPerWeek = workoutFrequencyPerWeek; }
    public String getTrainingLevel() { return trainingLevel; }
    public void setTrainingLevel(String trainingLevel) { this.trainingLevel = trainingLevel; }
    public String getEquipmentAvailable() { return equipmentAvailable; }
    public void setEquipmentAvailable(String equipmentAvailable) { this.equipmentAvailable = equipmentAvailable; }
    public Integer getDaysAvailablePerWeek() { return daysAvailablePerWeek; }
    public void setDaysAvailablePerWeek(Integer daysAvailablePerWeek) { this.daysAvailablePerWeek = daysAvailablePerWeek; }
    public Integer getPreferredDurationMinutes() { return preferredDurationMinutes; }
    public void setPreferredDurationMinutes(Integer preferredDurationMinutes) { this.preferredDurationMinutes = preferredDurationMinutes; }
    public String getLimitationsOrInjuries() { return limitationsOrInjuries; }
    public void setLimitationsOrInjuries(String limitationsOrInjuries) { this.limitationsOrInjuries = limitationsOrInjuries; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public List<ExercisePerformanceEntry> getExerciseLogs() { return exerciseLogs; }
    public void setExerciseLogs(List<ExercisePerformanceEntry> exerciseLogs) { this.exerciseLogs = exerciseLogs; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
