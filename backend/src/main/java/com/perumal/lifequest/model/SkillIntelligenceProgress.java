package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "skill_intelligence_progress")
@CompoundIndexes({
        @CompoundIndex(name = "skill_intel_user_key_idx", def = "{'userId': 1, 'skillKey': 1}", unique = true)
})
public class SkillIntelligenceProgress {

    @Id
    private String id;
    private String userId;
    private String skillKey;
    private String skillName;
    private String category;
    private String difficulty;

    /** LOCKED, AVAILABLE, LEARNING, PRACTICED, PROFICIENT, MASTERED */
    private String masteryStage = "AVAILABLE";
    private int masteryPercent = 0;

    private List<String> completedLessonIds = new ArrayList<>();
    private List<String> completedResourceTitles = new ArrayList<>();
    private List<String> practiceNotes = new ArrayList<>();
    private List<String> wrongQuestionIds = new ArrayList<>();

    private int practiceAttempts = 0;
    private int learningMinutes = 0;
    private int quizAttempts = 0;
    private int bestQuizScore = 0;
    private int lastQuizScore = 0;
    private boolean projectCompleted = false;
    private String challengeEvidence;

    private Instant startedAt;
    private Instant lastActivityAt;
    private Instant masteredAt;
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getSkillKey() { return skillKey; }
    public void setSkillKey(String skillKey) { this.skillKey = skillKey; }

    public String getSkillName() { return skillName; }
    public void setSkillName(String skillName) { this.skillName = skillName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public String getMasteryStage() { return masteryStage; }
    public void setMasteryStage(String masteryStage) { this.masteryStage = masteryStage; }

    public int getMasteryPercent() { return masteryPercent; }
    public void setMasteryPercent(int masteryPercent) { this.masteryPercent = masteryPercent; }

    public List<String> getCompletedLessonIds() { return completedLessonIds; }
    public void setCompletedLessonIds(List<String> completedLessonIds) { this.completedLessonIds = completedLessonIds != null ? completedLessonIds : new ArrayList<>(); }

    public List<String> getCompletedResourceTitles() { return completedResourceTitles; }
    public void setCompletedResourceTitles(List<String> completedResourceTitles) { this.completedResourceTitles = completedResourceTitles != null ? completedResourceTitles : new ArrayList<>(); }

    public List<String> getPracticeNotes() { return practiceNotes; }
    public void setPracticeNotes(List<String> practiceNotes) { this.practiceNotes = practiceNotes != null ? practiceNotes : new ArrayList<>(); }

    public List<String> getWrongQuestionIds() { return wrongQuestionIds; }
    public void setWrongQuestionIds(List<String> wrongQuestionIds) { this.wrongQuestionIds = wrongQuestionIds != null ? wrongQuestionIds : new ArrayList<>(); }

    public int getPracticeAttempts() { return practiceAttempts; }
    public void setPracticeAttempts(int practiceAttempts) { this.practiceAttempts = practiceAttempts; }

    public int getLearningMinutes() { return learningMinutes; }
    public void setLearningMinutes(int learningMinutes) { this.learningMinutes = learningMinutes; }

    public int getQuizAttempts() { return quizAttempts; }
    public void setQuizAttempts(int quizAttempts) { this.quizAttempts = quizAttempts; }

    public int getBestQuizScore() { return bestQuizScore; }
    public void setBestQuizScore(int bestQuizScore) { this.bestQuizScore = bestQuizScore; }

    public int getLastQuizScore() { return lastQuizScore; }
    public void setLastQuizScore(int lastQuizScore) { this.lastQuizScore = lastQuizScore; }

    public boolean isProjectCompleted() { return projectCompleted; }
    public void setProjectCompleted(boolean projectCompleted) { this.projectCompleted = projectCompleted; }

    public String getChallengeEvidence() { return challengeEvidence; }
    public void setChallengeEvidence(String challengeEvidence) { this.challengeEvidence = challengeEvidence; }

    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }

    public Instant getLastActivityAt() { return lastActivityAt; }
    public void setLastActivityAt(Instant lastActivityAt) { this.lastActivityAt = lastActivityAt; }

    public Instant getMasteredAt() { return masteredAt; }
    public void setMasteredAt(Instant masteredAt) { this.masteredAt = masteredAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
