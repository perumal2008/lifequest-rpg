package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "gov_jobs")
@CompoundIndex(name = "gov_job_user_updated", def = "{'userId': 1, 'updatedAt': -1}")
public class GovJobRecord {

    @Id
    private String id;

    private String userId;

    private String recruitmentName;
    private String department;
    private String region = "TAMIL_NADU"; // TAMIL_NADU or CENTRAL_INDIA
    private String board = "TNPSC"; // TNPSC, TNUSRB, TRB, MRB, UPSC, SSC, RRB, BANKING, OTHER
    private String applicationStartDate;
    private String applicationEndDate;
    private String qualification;
    private String ageLimit;
    private String vacancies;
    private String salary;
    private String officialNotificationUrl;
    private String eligibilityStatus = "CHECK_REQUIRED";
    private String applicationStatus = "NOT_APPLIED";
    private boolean verifiedOfficial = false;
    private String notes;
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getRecruitmentName() { return recruitmentName; }
    public void setRecruitmentName(String recruitmentName) { this.recruitmentName = recruitmentName; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
    public String getBoard() { return board; }
    public void setBoard(String board) { this.board = board; }
    public String getApplicationStartDate() { return applicationStartDate; }
    public void setApplicationStartDate(String applicationStartDate) { this.applicationStartDate = applicationStartDate; }
    public String getApplicationEndDate() { return applicationEndDate; }
    public void setApplicationEndDate(String applicationEndDate) { this.applicationEndDate = applicationEndDate; }
    public String getQualification() { return qualification; }
    public void setQualification(String qualification) { this.qualification = qualification; }
    public String getAgeLimit() { return ageLimit; }
    public void setAgeLimit(String ageLimit) { this.ageLimit = ageLimit; }
    public String getVacancies() { return vacancies; }
    public void setVacancies(String vacancies) { this.vacancies = vacancies; }
    public String getSalary() { return salary; }
    public void setSalary(String salary) { this.salary = salary; }
    public String getOfficialNotificationUrl() { return officialNotificationUrl; }
    public void setOfficialNotificationUrl(String officialNotificationUrl) { this.officialNotificationUrl = officialNotificationUrl; }
    public String getEligibilityStatus() { return eligibilityStatus; }
    public void setEligibilityStatus(String eligibilityStatus) { this.eligibilityStatus = eligibilityStatus; }
    public String getApplicationStatus() { return applicationStatus; }
    public void setApplicationStatus(String applicationStatus) { this.applicationStatus = applicationStatus; }
    public boolean isVerifiedOfficial() { return verifiedOfficial; }
    public void setVerifiedOfficial(boolean verifiedOfficial) { this.verifiedOfficial = verifiedOfficial; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
