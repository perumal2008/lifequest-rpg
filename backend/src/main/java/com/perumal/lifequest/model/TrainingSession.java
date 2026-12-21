package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "training_sessions")
@CompoundIndex(name = "user_session_date_unique", def = "{'userId': 1, 'sessionDate': 1}", unique = true)
public class TrainingSession {
    @Id
    private String id;

    private String userId;
    private LocalDate sessionDate;
    private String dayOfWeek;
    private String sessionTitle;
    private String focusType; // PUSH, LOWER_BODY, PULL_BACK, CORE, ACTIVE_RECOVERY, FULL_BODY, CARDIO_CORE, REST
    private String selectedSector;
    private String objective;
    private int estimatedMinutes;
    private String trainingStage;
    private String difficultyTier = "BEGINNER";
    private List<String> muscleGroups = new ArrayList<>();
    private List<String> warmupSteps = new ArrayList<>();
    private List<String> cooldownSteps = new ArrayList<>();
    private boolean warmupCompleted = false;
    private List<SessionExercise> exercises = new ArrayList<>();
    private String recoveryAdjustment;
    private String status = "NOT_STARTED"; // NOT_STARTED, IN_PROGRESS, PAUSED, COMPLETED
    private long xpReward = 20L;
    private long totalXpEarned = 0L;
    private Integer perceivedEffort; // RPE 1..10
    private String notes;
    private String rewardTransactionUid;
    private Instant completedAt;
    private Instant createdAt = Instant.now();

    public static class LoggedSet {
        private int setNumber;
        private int value; // reps or seconds or minutes
        private String unit = "reps";
        private String resistance;
        private Instant recordedAt = Instant.now();

        public int getSetNumber() { return setNumber; }
        public void setSetNumber(int setNumber) { this.setNumber = setNumber; }
        public int getValue() { return value; }
        public void setValue(int value) { this.value = value; }
        public String getUnit() { return unit; }
        public void setUnit(String unit) { this.unit = unit; }
        public String getResistance() { return resistance; }
        public void setResistance(String resistance) { this.resistance = resistance; }
        public Instant getRecordedAt() { return recordedAt; }
        public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
    }

    public static class SessionExercise {
        private String exerciseCode;
        private String name;
        private String ladderType; // PUSH, SQUAT, PULL, CORE, CARDIO, MOBILITY
        private int progressionStage;
        private String primaryMuscles;
        private String supportingMuscles;
        private String startingPosition;
        private List<String> steps = new ArrayList<>();
        private String breathing;
        private int sets;
        private String targetReps;
        private int targetMinReps = 6;
        private String unit = "reps"; // reps | seconds | minutes
        private int restSeconds = 60;
        private String beginnerAlt;
        private String progressionAlt;
        private String commonMistakes;
        private String safetyNotes;
        private String equipmentNote;
        private String tempo;
        private String resistance;
        private String previousPerformance;
        private String nextTarget;
        private List<LoggedSet> completedSets = new ArrayList<>();
        private boolean exerciseXpAwarded = false;
        private boolean personalRecordXpAwarded = false;
        private boolean personalRecordAchieved = false;
        private boolean completed = false;
        private boolean skipped = false;

        public String getExerciseCode() { return exerciseCode; }
        public void setExerciseCode(String exerciseCode) { this.exerciseCode = exerciseCode; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getLadderType() { return ladderType; }
        public void setLadderType(String ladderType) { this.ladderType = ladderType; }
        public int getProgressionStage() { return progressionStage; }
        public void setProgressionStage(int progressionStage) { this.progressionStage = progressionStage; }
        public String getPrimaryMuscles() { return primaryMuscles; }
        public void setPrimaryMuscles(String primaryMuscles) { this.primaryMuscles = primaryMuscles; }
        public String getSupportingMuscles() { return supportingMuscles; }
        public void setSupportingMuscles(String supportingMuscles) { this.supportingMuscles = supportingMuscles; }
        public String getStartingPosition() { return startingPosition; }
        public void setStartingPosition(String startingPosition) { this.startingPosition = startingPosition; }
        public List<String> getSteps() { return steps; }
        public void setSteps(List<String> steps) { this.steps = steps; }
        public String getBreathing() { return breathing; }
        public void setBreathing(String breathing) { this.breathing = breathing; }
        public int getSets() { return sets; }
        public void setSets(int sets) { this.sets = sets; }
        public String getTargetReps() { return targetReps; }
        public void setTargetReps(String targetReps) { this.targetReps = targetReps; }
        public int getTargetMinReps() { return targetMinReps; }
        public void setTargetMinReps(int targetMinReps) { this.targetMinReps = targetMinReps; }
        public String getUnit() { return unit; }
        public void setUnit(String unit) { this.unit = unit; }
        public int getRestSeconds() { return restSeconds; }
        public void setRestSeconds(int restSeconds) { this.restSeconds = restSeconds; }
        public String getBeginnerAlt() { return beginnerAlt; }
        public void setBeginnerAlt(String beginnerAlt) { this.beginnerAlt = beginnerAlt; }
        public String getProgressionAlt() { return progressionAlt; }
        public void setProgressionAlt(String progressionAlt) { this.progressionAlt = progressionAlt; }
        public String getCommonMistakes() { return commonMistakes; }
        public void setCommonMistakes(String commonMistakes) { this.commonMistakes = commonMistakes; }
        public String getSafetyNotes() { return safetyNotes; }
        public void setSafetyNotes(String safetyNotes) { this.safetyNotes = safetyNotes; }
        public String getEquipmentNote() { return equipmentNote; }
        public void setEquipmentNote(String equipmentNote) { this.equipmentNote = equipmentNote; }
        public String getTempo() { return tempo; }
        public void setTempo(String tempo) { this.tempo = tempo; }
        public String getResistance() { return resistance; }
        public void setResistance(String resistance) { this.resistance = resistance; }
        public String getPreviousPerformance() { return previousPerformance; }
        public void setPreviousPerformance(String previousPerformance) { this.previousPerformance = previousPerformance; }
        public String getNextTarget() { return nextTarget; }
        public void setNextTarget(String nextTarget) { this.nextTarget = nextTarget; }
        public List<LoggedSet> getCompletedSets() { return completedSets; }
        public void setCompletedSets(List<LoggedSet> completedSets) { this.completedSets = completedSets; }
        public boolean isExerciseXpAwarded() { return exerciseXpAwarded; }
        public void setExerciseXpAwarded(boolean exerciseXpAwarded) { this.exerciseXpAwarded = exerciseXpAwarded; }
        public boolean isPersonalRecordXpAwarded() { return personalRecordXpAwarded; }
        public void setPersonalRecordXpAwarded(boolean personalRecordXpAwarded) { this.personalRecordXpAwarded = personalRecordXpAwarded; }
        public boolean isPersonalRecordAchieved() { return personalRecordAchieved; }
        public void setPersonalRecordAchieved(boolean personalRecordAchieved) { this.personalRecordAchieved = personalRecordAchieved; }
        public boolean isCompleted() { return completed; }
        public void setCompleted(boolean completed) { this.completed = completed; }
        public boolean isSkipped() { return skipped; }
        public void setSkipped(boolean skipped) { this.skipped = skipped; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public LocalDate getSessionDate() { return sessionDate; }
    public void setSessionDate(LocalDate sessionDate) { this.sessionDate = sessionDate; }
    public String getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(String dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    public String getSessionTitle() { return sessionTitle; }
    public void setSessionTitle(String sessionTitle) { this.sessionTitle = sessionTitle; }
    public String getFocusType() { return focusType; }
    public void setFocusType(String focusType) { this.focusType = focusType; }
    public String getSelectedSector() { return selectedSector; }
    public void setSelectedSector(String selectedSector) { this.selectedSector = selectedSector; }
    public String getObjective() { return objective; }
    public void setObjective(String objective) { this.objective = objective; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public void setEstimatedMinutes(int estimatedMinutes) { this.estimatedMinutes = estimatedMinutes; }
    public String getTrainingStage() { return trainingStage; }
    public void setTrainingStage(String trainingStage) { this.trainingStage = trainingStage; }
    public String getDifficultyTier() { return difficultyTier; }
    public void setDifficultyTier(String difficultyTier) { this.difficultyTier = difficultyTier; }
    public List<String> getMuscleGroups() { return muscleGroups; }
    public void setMuscleGroups(List<String> muscleGroups) { this.muscleGroups = muscleGroups; }
    public List<String> getWarmupSteps() { return warmupSteps; }
    public void setWarmupSteps(List<String> warmupSteps) { this.warmupSteps = warmupSteps; }
    public List<String> getCooldownSteps() { return cooldownSteps; }
    public void setCooldownSteps(List<String> cooldownSteps) { this.cooldownSteps = cooldownSteps; }
    public boolean isWarmupCompleted() { return warmupCompleted; }
    public void setWarmupCompleted(boolean warmupCompleted) { this.warmupCompleted = warmupCompleted; }
    public List<SessionExercise> getExercises() { return exercises; }
    public void setExercises(List<SessionExercise> exercises) { this.exercises = exercises; }
    public String getRecoveryAdjustment() { return recoveryAdjustment; }
    public void setRecoveryAdjustment(String recoveryAdjustment) { this.recoveryAdjustment = recoveryAdjustment; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public long getXpReward() { return xpReward; }
    public void setXpReward(long xpReward) { this.xpReward = xpReward; }
    public long getTotalXpEarned() { return totalXpEarned; }
    public void setTotalXpEarned(long totalXpEarned) { this.totalXpEarned = totalXpEarned; }
    public Integer getPerceivedEffort() { return perceivedEffort; }
    public void setPerceivedEffort(Integer perceivedEffort) { this.perceivedEffort = perceivedEffort; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getRewardTransactionUid() { return rewardTransactionUid; }
    public void setRewardTransactionUid(String rewardTransactionUid) { this.rewardTransactionUid = rewardTransactionUid; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
