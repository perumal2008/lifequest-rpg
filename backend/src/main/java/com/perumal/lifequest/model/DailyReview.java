package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "daily_reviews")
@CompoundIndex(name = "daily_review_user_date", def = "{'userId': 1, 'reviewDate': 1}", unique = true)
public class DailyReview {
    @Id
    private String id;

    private String userId;
    /** YYYY-MM-DD in Asia/Kolkata */
    private String reviewDate;

    private TopThree topThree = new TopThree();
    private List<DistractionEntry> distractions = new ArrayList<>();

    private String completedSummary;
    private String learnedSummary;
    private String distractedBySummary;
    private String improveTomorrow;
    private String tomorrowTopTask;
    private Instant submittedAt;
    private Instant updatedAt;

    public static class TopThree {
        private String govExamTask;
        private String academicOrTechTask;
        private String personalDevTask;
        private boolean govDone = false;
        private boolean academicDone = false;
        private boolean personalDone = false;

        public String getGovExamTask() { return govExamTask; }
        public void setGovExamTask(String govExamTask) { this.govExamTask = govExamTask; }
        public String getAcademicOrTechTask() { return academicOrTechTask; }
        public void setAcademicOrTechTask(String academicOrTechTask) { this.academicOrTechTask = academicOrTechTask; }
        public String getPersonalDevTask() { return personalDevTask; }
        public void setPersonalDevTask(String personalDevTask) { this.personalDevTask = personalDevTask; }
        public boolean isGovDone() { return govDone; }
        public void setGovDone(boolean govDone) { this.govDone = govDone; }
        public boolean isAcademicDone() { return academicDone; }
        public void setAcademicDone(boolean academicDone) { this.academicDone = academicDone; }
        public boolean isPersonalDone() { return personalDone; }
        public void setPersonalDone(boolean personalDone) { this.personalDone = personalDone; }
    }

    public static class DistractionEntry {
        private String id;
        /** PHONE, SOCIAL_MEDIA, BROWSING, INTERRUPTION */
        private String type;
        private int minutes;
        private String note;
        private Instant recordedAt;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public int getMinutes() { return minutes; }
        public void setMinutes(int minutes) { this.minutes = minutes; }
        public String getNote() { return note; }
        public void setNote(String note) { this.note = note; }
        public Instant getRecordedAt() { return recordedAt; }
        public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getReviewDate() { return reviewDate; }
    public void setReviewDate(String reviewDate) { this.reviewDate = reviewDate; }
    public TopThree getTopThree() { return topThree; }
    public void setTopThree(TopThree topThree) { this.topThree = topThree; }
    public List<DistractionEntry> getDistractions() { return distractions; }
    public void setDistractions(List<DistractionEntry> distractions) { this.distractions = distractions; }
    public String getCompletedSummary() { return completedSummary; }
    public void setCompletedSummary(String completedSummary) { this.completedSummary = completedSummary; }
    public String getLearnedSummary() { return learnedSummary; }
    public void setLearnedSummary(String learnedSummary) { this.learnedSummary = learnedSummary; }
    public String getDistractedBySummary() { return distractedBySummary; }
    public void setDistractedBySummary(String distractedBySummary) { this.distractedBySummary = distractedBySummary; }
    public String getImproveTomorrow() { return improveTomorrow; }
    public void setImproveTomorrow(String improveTomorrow) { this.improveTomorrow = improveTomorrow; }
    public String getTomorrowTopTask() { return tomorrowTopTask; }
    public void setTomorrowTopTask(String tomorrowTopTask) { this.tomorrowTopTask = tomorrowTopTask; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
