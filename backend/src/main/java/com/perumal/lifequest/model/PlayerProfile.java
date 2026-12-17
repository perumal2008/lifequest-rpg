package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "player_profiles")
public class PlayerProfile {
    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;

    private String playerName;
    private String email;
    private String avatarUrl;
    private String education = "UNKNOWN";
    private String institution = "UNKNOWN";
    private String degreeSpecialization = "UNKNOWN";
    private String currentSemester = "UNKNOWN";
    private List<String> academicGoals = new ArrayList<>();
    private List<String> careerGoals = new ArrayList<>();
    private List<String> technicalInterests = new ArrayList<>();
    private List<String> learningGoals = new ArrayList<>();
    private List<String> fitnessGoals = new ArrayList<>();
    private String preferredStudyHours = "UNKNOWN";
    private Integer availableDailyMinutes;
    private Enums.MissionDifficulty preferredMissionDifficulty = Enums.MissionDifficulty.ADAPTIVE;

    private Enums.PlayerClass primaryClass = Enums.PlayerClass.BALANCED_SPECIALIST;
    private List<String> secondarySpecializations = new ArrayList<>();
    private String careerSpecialization = "UNKNOWN";

    private int level = 1;
    private String rank = "Beginner";
    private long totalXp = 0L;
    private long currentLevelXp = 0L;
    private long xpForNextLevel = 500L;
    private int currentStreak = 0;
    private int bestStreak = 0;
    private LocalDate lastActiveDate;

    private List<HistoricalClaim> verifiedAchievements = new ArrayList<>();
    private List<HistoricalClaim> userReportedAchievements = new ArrayList<>();
    private List<String> strengths = new ArrayList<>();
    private List<String> weaknesses = new ArrayList<>();
    private List<String> aiRecommendations = new ArrayList<>();
    private String assessmentStatus = "INITIALIZED_WITH_UNKNOWNS";

    private Instant createdAt;
    private Instant updatedAt;

    public static class HistoricalClaim {
        private String id;
        private String title;
        private String category;
        private String description;
        private Enums.ClaimVerificationState verificationState = Enums.ClaimVerificationState.USER_REPORTED;
        private String evidence;
        private Instant recordedAt;
        private Instant verifiedAt;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Enums.ClaimVerificationState getVerificationState() { return verificationState; }
        public void setVerificationState(Enums.ClaimVerificationState verificationState) { this.verificationState = verificationState; }
        public String getEvidence() { return evidence; }
        public void setEvidence(String evidence) { this.evidence = evidence; }
        public Instant getRecordedAt() { return recordedAt; }
        public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
        public Instant getVerifiedAt() { return verifiedAt; }
        public void setVerifiedAt(Instant verifiedAt) { this.verifiedAt = verifiedAt; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getPlayerName() { return playerName; }
    public void setPlayerName(String playerName) { this.playerName = playerName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public String getEducation() { return education; }
    public void setEducation(String education) { this.education = education; }
    public String getInstitution() { return institution; }
    public void setInstitution(String institution) { this.institution = institution; }
    public String getDegreeSpecialization() { return degreeSpecialization; }
    public void setDegreeSpecialization(String degreeSpecialization) { this.degreeSpecialization = degreeSpecialization; }
    public String getCurrentSemester() { return currentSemester; }
    public void setCurrentSemester(String currentSemester) { this.currentSemester = currentSemester; }
    public List<String> getAcademicGoals() { return academicGoals; }
    public void setAcademicGoals(List<String> academicGoals) { this.academicGoals = academicGoals; }
    public List<String> getCareerGoals() { return careerGoals; }
    public void setCareerGoals(List<String> careerGoals) { this.careerGoals = careerGoals; }
    public List<String> getTechnicalInterests() { return technicalInterests; }
    public void setTechnicalInterests(List<String> technicalInterests) { this.technicalInterests = technicalInterests; }
    public List<String> getLearningGoals() { return learningGoals; }
    public void setLearningGoals(List<String> learningGoals) { this.learningGoals = learningGoals; }
    public List<String> getFitnessGoals() { return fitnessGoals; }
    public void setFitnessGoals(List<String> fitnessGoals) { this.fitnessGoals = fitnessGoals; }
    public String getPreferredStudyHours() { return preferredStudyHours; }
    public void setPreferredStudyHours(String preferredStudyHours) { this.preferredStudyHours = preferredStudyHours; }
    public Integer getAvailableDailyMinutes() { return availableDailyMinutes; }
    public void setAvailableDailyMinutes(Integer availableDailyMinutes) { this.availableDailyMinutes = availableDailyMinutes; }
    public Enums.MissionDifficulty getPreferredMissionDifficulty() { return preferredMissionDifficulty; }
    public void setPreferredMissionDifficulty(Enums.MissionDifficulty preferredMissionDifficulty) { this.preferredMissionDifficulty = preferredMissionDifficulty; }
    public Enums.PlayerClass getPrimaryClass() { return primaryClass; }
    public void setPrimaryClass(Enums.PlayerClass primaryClass) { this.primaryClass = primaryClass; }
    public List<String> getSecondarySpecializations() { return secondarySpecializations; }
    public void setSecondarySpecializations(List<String> secondarySpecializations) { this.secondarySpecializations = secondarySpecializations; }
    public String getCareerSpecialization() { return careerSpecialization; }
    public void setCareerSpecialization(String careerSpecialization) { this.careerSpecialization = careerSpecialization; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public String getRank() { return rank; }
    public void setRank(String rank) { this.rank = rank; }
    public long getTotalXp() { return totalXp; }
    public void setTotalXp(long totalXp) { this.totalXp = totalXp; }
    public long getCurrentLevelXp() { return currentLevelXp; }
    public void setCurrentLevelXp(long currentLevelXp) { this.currentLevelXp = currentLevelXp; }
    public long getXpForNextLevel() { return xpForNextLevel; }
    public void setXpForNextLevel(long xpForNextLevel) { this.xpForNextLevel = xpForNextLevel; }
    public int getCurrentStreak() { return currentStreak; }
    public void setCurrentStreak(int currentStreak) { this.currentStreak = currentStreak; }
    public int getBestStreak() { return bestStreak; }
    public void setBestStreak(int bestStreak) { this.bestStreak = bestStreak; }
    public LocalDate getLastActiveDate() { return lastActiveDate; }
    public void setLastActiveDate(LocalDate lastActiveDate) { this.lastActiveDate = lastActiveDate; }
    public List<HistoricalClaim> getVerifiedAchievements() { return verifiedAchievements; }
    public void setVerifiedAchievements(List<HistoricalClaim> verifiedAchievements) { this.verifiedAchievements = verifiedAchievements; }
    public List<HistoricalClaim> getUserReportedAchievements() { return userReportedAchievements; }
    public void setUserReportedAchievements(List<HistoricalClaim> userReportedAchievements) { this.userReportedAchievements = userReportedAchievements; }
    public List<String> getStrengths() { return strengths; }
    public void setStrengths(List<String> strengths) { this.strengths = strengths; }
    public List<String> getWeaknesses() { return weaknesses; }
    public void setWeaknesses(List<String> weaknesses) { this.weaknesses = weaknesses; }
    public List<String> getAiRecommendations() { return aiRecommendations; }
    public void setAiRecommendations(List<String> aiRecommendations) { this.aiRecommendations = aiRecommendations; }
    public String getAssessmentStatus() { return assessmentStatus; }
    public void setAssessmentStatus(String assessmentStatus) { this.assessmentStatus = assessmentStatus; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
