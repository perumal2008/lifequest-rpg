package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "gov_exams")
public class GovExamRecord {

    @Id
    private String id;

    @Indexed
    private String userId;

    private String examName;
    private String targetYear;
    private Integer totalTopics = 0;
    private Integer topicsCompleted = 0;
    private Integer revisionCount = 0;
    private Integer practiceQuestions = 0;
    private Integer correctAnswers = 0;
    private Integer incorrectAnswers = 0;
    private Integer mockTestCount = 0;
    private Double latestMockScore;
    private Double bestMockScore;
    private Integer mockTestRank;
    private Integer pyqCompleted = 0;
    private Integer currentAffairsCount = 0;
    private String weakAreas;
    private Instant updatedAt;

    public double getSyllabusPercent() {
        if (totalTopics == null || totalTopics <= 0 || topicsCompleted == null) return 0.0;
        return Math.min(100.0, Math.round((topicsCompleted * 1000.0) / totalTopics) / 10.0);
    }

    public double getAccuracyPercent() {
        int c = correctAnswers != null ? correctAnswers : 0;
        int w = incorrectAnswers != null ? incorrectAnswers : 0;
        if (c + w <= 0) return 0.0;
        return Math.round((c * 1000.0) / (c + w)) / 10.0;
    }

    /**
     * Internal preparation indicator (never a selection probability prediction).
     */
    public double getReadinessIndicator() {
        double syllabus = getSyllabusPercent();
        double accuracy = getAccuracyPercent();
        double revBonus = Math.min(15.0, (revisionCount != null ? revisionCount : 0) * 1.5);
        double mockBonus = Math.min(15.0, (mockTestCount != null ? mockTestCount : 0) * 2.5);
        if (syllabus == 0.0 && accuracy == 0.0 && revBonus == 0.0 && mockBonus == 0.0) return 0.0;
        return Math.min(100.0, Math.round((syllabus * 0.45 + accuracy * 0.25 + revBonus + mockBonus) * 10.0) / 10.0);
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getExamName() { return examName; }
    public void setExamName(String examName) { this.examName = examName; }
    public String getTargetYear() { return targetYear; }
    public void setTargetYear(String targetYear) { this.targetYear = targetYear; }
    public Integer getTotalTopics() { return totalTopics; }
    public void setTotalTopics(Integer totalTopics) { this.totalTopics = totalTopics; }
    public Integer getTopicsCompleted() { return topicsCompleted; }
    public void setTopicsCompleted(Integer topicsCompleted) { this.topicsCompleted = topicsCompleted; }
    public Integer getRevisionCount() { return revisionCount; }
    public void setRevisionCount(Integer revisionCount) { this.revisionCount = revisionCount; }
    public Integer getPracticeQuestions() { return practiceQuestions; }
    public void setPracticeQuestions(Integer practiceQuestions) { this.practiceQuestions = practiceQuestions; }
    public Integer getCorrectAnswers() { return correctAnswers; }
    public void setCorrectAnswers(Integer correctAnswers) { this.correctAnswers = correctAnswers; }
    public Integer getIncorrectAnswers() { return incorrectAnswers; }
    public void setIncorrectAnswers(Integer incorrectAnswers) { this.incorrectAnswers = incorrectAnswers; }
    public Integer getMockTestCount() { return mockTestCount; }
    public void setMockTestCount(Integer mockTestCount) { this.mockTestCount = mockTestCount; }
    public Double getLatestMockScore() { return latestMockScore; }
    public void setLatestMockScore(Double latestMockScore) { this.latestMockScore = latestMockScore; }
    public Double getBestMockScore() { return bestMockScore; }
    public void setBestMockScore(Double bestMockScore) { this.bestMockScore = bestMockScore; }
    public Integer getMockTestRank() { return mockTestRank; }
    public void setMockTestRank(Integer mockTestRank) { this.mockTestRank = mockTestRank; }
    public Integer getPyqCompleted() { return pyqCompleted; }
    public void setPyqCompleted(Integer pyqCompleted) { this.pyqCompleted = pyqCompleted; }
    public Integer getCurrentAffairsCount() { return currentAffairsCount; }
    public void setCurrentAffairsCount(Integer currentAffairsCount) { this.currentAffairsCount = currentAffairsCount; }
    public String getWeakAreas() { return weakAreas; }
    public void setWeakAreas(String weakAreas) { this.weakAreas = weakAreas; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
