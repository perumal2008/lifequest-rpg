package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "academic_records")
public class AcademicRecord {

    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;

    private String university = "Anna University";
    private String degree = "B.E.";
    private String department;
    private String currentSemester;
    private String academicYear;
    private Double cgpa;
    private Integer backlogs;
    private Double attendancePercent;
    private List<SubjectEntry> subjects = new ArrayList<>();
    private Instant updatedAt;

    public static class SubjectEntry {
        private String id;
        private String code;
        private String name;
        private Integer totalUnits = 5;
        private Integer completedUnits = 0;
        private Integer topicsCompleted = 0;
        private Double internalMarks;
        private Double semesterMarks;
        private String notes;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public Integer getTotalUnits() { return totalUnits; }
        public void setTotalUnits(Integer totalUnits) { this.totalUnits = totalUnits; }
        public Integer getCompletedUnits() { return completedUnits; }
        public void setCompletedUnits(Integer completedUnits) { this.completedUnits = completedUnits; }
        public Integer getTopicsCompleted() { return topicsCompleted; }
        public void setTopicsCompleted(Integer topicsCompleted) { this.topicsCompleted = topicsCompleted; }
        public Double getInternalMarks() { return internalMarks; }
        public void setInternalMarks(Double internalMarks) { this.internalMarks = internalMarks; }
        public Double getSemesterMarks() { return semesterMarks; }
        public void setSemesterMarks(Double semesterMarks) { this.semesterMarks = semesterMarks; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getUniversity() { return university; }
    public void setUniversity(String university) { this.university = university; }
    public String getDegree() { return degree; }
    public void setDegree(String degree) { this.degree = degree; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getCurrentSemester() { return currentSemester; }
    public void setCurrentSemester(String currentSemester) { this.currentSemester = currentSemester; }
    public String getAcademicYear() { return academicYear; }
    public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }
    public Double getCgpa() { return cgpa; }
    public void setCgpa(Double cgpa) { this.cgpa = cgpa; }
    public Integer getBacklogs() { return backlogs; }
    public void setBacklogs(Integer backlogs) { this.backlogs = backlogs; }
    public Double getAttendancePercent() { return attendancePercent; }
    public void setAttendancePercent(Double attendancePercent) { this.attendancePercent = attendancePercent; }
    public List<SubjectEntry> getSubjects() { return subjects; }
    public void setSubjects(List<SubjectEntry> subjects) { this.subjects = subjects; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
