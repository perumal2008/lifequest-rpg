package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "workouts")
@CompoundIndex(name = "user_workout_created_idx", def = "{'userId': 1, 'createdAt': -1}")
public class WorkoutRecord {
    @Id
    private String id;

    private String userId;
    private String recordType = "WORKOUT_MISSION"; // READINESS_PROFILE or WORKOUT_MISSION
    private FitnessReadiness readiness;

    private String title;
    private Enums.WorkoutFocus focusCategory;
    private String difficulty = "BEGINNER";
    private String warmup;
    private List<ExerciseItem> exercises = new ArrayList<>();
    private String cooldownAndRecovery;
    private String safetyNotice;
    private String completionCriteria;
    private long xpReward = 25L;
    private Enums.WorkoutStatus status = Enums.WorkoutStatus.AVAILABLE;
    private String completionEvidence;
    private Instant completedAt;
    private Instant createdAt;

    public static class FitnessReadiness {
        private String fitnessExperience; // NONE, BEGINNER, INTERMEDIATE, EXPERIENCED
        private String currentAbility;
        private List<String> availableEquipment = new ArrayList<>();
        private Integer availableTrainingDaysPerWeek;
        private Integer trainingDurationMinutes;
        private List<String> fitnessGoals = new ArrayList<>();
        private String physicalLimitations;
        private Instant assessedAt;

        public String getFitnessExperience() { return fitnessExperience; }
        public void setFitnessExperience(String fitnessExperience) { this.fitnessExperience = fitnessExperience; }
        public String getCurrentAbility() { return currentAbility; }
        public void setCurrentAbility(String currentAbility) { this.currentAbility = currentAbility; }
        public List<String> getAvailableEquipment() { return availableEquipment; }
        public void setAvailableEquipment(List<String> availableEquipment) { this.availableEquipment = availableEquipment; }
        public Integer getAvailableTrainingDaysPerWeek() { return availableTrainingDaysPerWeek; }
        public void setAvailableTrainingDaysPerWeek(Integer availableTrainingDaysPerWeek) { this.availableTrainingDaysPerWeek = availableTrainingDaysPerWeek; }
        public Integer getTrainingDurationMinutes() { return trainingDurationMinutes; }
        public void setTrainingDurationMinutes(Integer trainingDurationMinutes) { this.trainingDurationMinutes = trainingDurationMinutes; }
        public List<String> getFitnessGoals() { return fitnessGoals; }
        public void setFitnessGoals(List<String> fitnessGoals) { this.fitnessGoals = fitnessGoals; }
        public String getPhysicalLimitations() { return physicalLimitations; }
        public void setPhysicalLimitations(String physicalLimitations) { this.physicalLimitations = physicalLimitations; }
        public Instant getAssessedAt() { return assessedAt; }
        public void setAssessedAt(Instant assessedAt) { this.assessedAt = assessedAt; }
    }

    public static class ExerciseItem {
        private String name;
        private int sets;
        private String repsOrDuration;
        private int restSeconds;
        private String difficulty;
        private String techniqueInstructions;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getSets() { return sets; }
        public void setSets(int sets) { this.sets = sets; }
        public String getRepsOrDuration() { return repsOrDuration; }
        public void setRepsOrDuration(String repsOrDuration) { this.repsOrDuration = repsOrDuration; }
        public int getRestSeconds() { return restSeconds; }
        public void setRestSeconds(int restSeconds) { this.restSeconds = restSeconds; }
        public String getDifficulty() { return difficulty; }
        public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
        public String getTechniqueInstructions() { return techniqueInstructions; }
        public void setTechniqueInstructions(String techniqueInstructions) { this.techniqueInstructions = techniqueInstructions; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getRecordType() { return recordType; }
    public void setRecordType(String recordType) { this.recordType = recordType; }
    public FitnessReadiness getReadiness() { return readiness; }
    public void setReadiness(FitnessReadiness readiness) { this.readiness = readiness; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Enums.WorkoutFocus getFocusCategory() { return focusCategory; }
    public void setFocusCategory(Enums.WorkoutFocus focusCategory) { this.focusCategory = focusCategory; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public String getWarmup() { return warmup; }
    public void setWarmup(String warmup) { this.warmup = warmup; }
    public List<ExerciseItem> getExercises() { return exercises; }
    public void setExercises(List<ExerciseItem> exercises) { this.exercises = exercises; }
    public String getCooldownAndRecovery() { return cooldownAndRecovery; }
    public void setCooldownAndRecovery(String cooldownAndRecovery) { this.cooldownAndRecovery = cooldownAndRecovery; }
    public String getSafetyNotice() { return safetyNotice; }
    public void setSafetyNotice(String safetyNotice) { this.safetyNotice = safetyNotice; }
    public String getCompletionCriteria() { return completionCriteria; }
    public void setCompletionCriteria(String completionCriteria) { this.completionCriteria = completionCriteria; }
    public long getXpReward() { return xpReward; }
    public void setXpReward(long xpReward) { this.xpReward = xpReward; }
    public Enums.WorkoutStatus getStatus() { return status; }
    public void setStatus(Enums.WorkoutStatus status) { this.status = status; }
    public String getCompletionEvidence() { return completionEvidence; }
    public void setCompletionEvidence(String completionEvidence) { this.completionEvidence = completionEvidence; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
