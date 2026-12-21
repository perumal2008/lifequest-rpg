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

@Document(collection = "physical_progress_states")
@CompoundIndex(name = "user_phys_progress_unique", def = "{'userId': 1}", unique = true)
public class PhysicalProgressState {
    @Id
    private String id;

    private String userId;
    private String trainingStage = "FOUNDATION"; // FOUNDATION, BEGINNER, INTERMEDIATE, ADVANCED
    private String selectedStrengthSector = "PUSH";
    private String selectedDifficultyTier = "BEGINNER";
    private int pushStage = 1;  // 1..7
    private int squatStage = 1; // 1..7
    private int pullStage = 1;  // 1..6 (only used if hasSafePullupBar)
    private int coreStage = 1;  // 1..4
    private boolean hasSafePullupBar = false;
    private boolean hasStableChair = false;
    private boolean hasMat = false;
    private String equipmentPreference = "NO_EQUIPMENT";
    private List<String> availableEquipment = new ArrayList<>();
    private boolean baselineCompleted = false;
    private Integer baselinePushups;
    private Integer baselineSquats;
    private Integer baselinePlankSeconds;
    private Integer baselineWalkMinutes;
    private int availableDaysPerWeek = 4;
    private int availableMinutesPerDay = 30;
    private String trainingGoals = "General strength, stamina, endurance & mobility at home";
    private String limitations = "None reported";
    private Map<String, String> weeklyWorkoutSectors = new LinkedHashMap<>();
    private Map<String, String> weeklyWorkoutStartTimes = new LinkedHashMap<>();
    private Map<String, LocalDate> muscleLastTrained = new LinkedHashMap<>();
    private int trainingStreakDays = 0;
    private LocalDate lastCompletedDate;
    private List<String> progressionLog = new ArrayList<>();
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getTrainingStage() { return trainingStage; }
    public void setTrainingStage(String trainingStage) { this.trainingStage = trainingStage; }
    public String getSelectedStrengthSector() { return selectedStrengthSector; }
    public void setSelectedStrengthSector(String selectedStrengthSector) { this.selectedStrengthSector = selectedStrengthSector; }
    public String getSelectedDifficultyTier() { return selectedDifficultyTier; }
    public void setSelectedDifficultyTier(String selectedDifficultyTier) { this.selectedDifficultyTier = selectedDifficultyTier; }
    public int getPushStage() { return pushStage; }
    public void setPushStage(int pushStage) { this.pushStage = pushStage; }
    public int getSquatStage() { return squatStage; }
    public void setSquatStage(int squatStage) { this.squatStage = squatStage; }
    public int getPullStage() { return pullStage; }
    public void setPullStage(int pullStage) { this.pullStage = pullStage; }
    public int getCoreStage() { return coreStage; }
    public void setCoreStage(int coreStage) { this.coreStage = coreStage; }
    public boolean isHasSafePullupBar() { return hasSafePullupBar; }
    public void setHasSafePullupBar(boolean hasSafePullupBar) { this.hasSafePullupBar = hasSafePullupBar; }
    public boolean isHasStableChair() { return hasStableChair; }
    public void setHasStableChair(boolean hasStableChair) { this.hasStableChair = hasStableChair; }
    public boolean isHasMat() { return hasMat; }
    public void setHasMat(boolean hasMat) { this.hasMat = hasMat; }
    public String getEquipmentPreference() { return equipmentPreference; }
    public void setEquipmentPreference(String equipmentPreference) { this.equipmentPreference = equipmentPreference; }
    public List<String> getAvailableEquipment() { return availableEquipment; }
    public void setAvailableEquipment(List<String> availableEquipment) { this.availableEquipment = availableEquipment; }
    public boolean isBaselineCompleted() { return baselineCompleted; }
    public void setBaselineCompleted(boolean baselineCompleted) { this.baselineCompleted = baselineCompleted; }
    public Integer getBaselinePushups() { return baselinePushups; }
    public void setBaselinePushups(Integer baselinePushups) { this.baselinePushups = baselinePushups; }
    public Integer getBaselineSquats() { return baselineSquats; }
    public void setBaselineSquats(Integer baselineSquats) { this.baselineSquats = baselineSquats; }
    public Integer getBaselinePlankSeconds() { return baselinePlankSeconds; }
    public void setBaselinePlankSeconds(Integer baselinePlankSeconds) { this.baselinePlankSeconds = baselinePlankSeconds; }
    public Integer getBaselineWalkMinutes() { return baselineWalkMinutes; }
    public void setBaselineWalkMinutes(Integer baselineWalkMinutes) { this.baselineWalkMinutes = baselineWalkMinutes; }
    public int getAvailableDaysPerWeek() { return availableDaysPerWeek; }
    public void setAvailableDaysPerWeek(int availableDaysPerWeek) { this.availableDaysPerWeek = availableDaysPerWeek; }
    public int getAvailableMinutesPerDay() { return availableMinutesPerDay; }
    public void setAvailableMinutesPerDay(int availableMinutesPerDay) { this.availableMinutesPerDay = availableMinutesPerDay; }
    public String getTrainingGoals() { return trainingGoals; }
    public void setTrainingGoals(String trainingGoals) { this.trainingGoals = trainingGoals; }
    public String getLimitations() { return limitations; }
    public void setLimitations(String limitations) { this.limitations = limitations; }
    public Map<String, String> getWeeklyWorkoutSectors() { return weeklyWorkoutSectors; }
    public void setWeeklyWorkoutSectors(Map<String, String> weeklyWorkoutSectors) { this.weeklyWorkoutSectors = weeklyWorkoutSectors; }
    public Map<String, String> getWeeklyWorkoutStartTimes() { return weeklyWorkoutStartTimes; }
    public void setWeeklyWorkoutStartTimes(Map<String, String> weeklyWorkoutStartTimes) { this.weeklyWorkoutStartTimes = weeklyWorkoutStartTimes; }
    public Map<String, LocalDate> getMuscleLastTrained() { return muscleLastTrained; }
    public void setMuscleLastTrained(Map<String, LocalDate> muscleLastTrained) { this.muscleLastTrained = muscleLastTrained; }
    public int getTrainingStreakDays() { return trainingStreakDays; }
    public void setTrainingStreakDays(int trainingStreakDays) { this.trainingStreakDays = trainingStreakDays; }
    public LocalDate getLastCompletedDate() { return lastCompletedDate; }
    public void setLastCompletedDate(LocalDate lastCompletedDate) { this.lastCompletedDate = lastCompletedDate; }
    public List<String> getProgressionLog() { return progressionLog; }
    public void setProgressionLog(List<String> progressionLog) { this.progressionLog = progressionLog; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
