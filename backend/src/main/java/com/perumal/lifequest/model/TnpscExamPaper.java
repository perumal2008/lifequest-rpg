package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "tnpsc_exam_papers")
@CompoundIndexes({
        @CompoundIndex(name = "tnpsc_paper_grp_yr_idx", def = "{'examGroup': 1, 'year': -1}")
})
public class TnpscExamPaper {

    @Id
    private String id;
    @Indexed(unique = true)
    private String paperCode;
    private String title;
    private String titleTamil;
    @Indexed
    private String examGroup;
    @Indexed
    private Integer year;
    private int questionCount;
    private int durationMinutes = 180;
    private List<String> languagesAvailable = new ArrayList<>();
    private List<String> questionIds = new ArrayList<>();
    private boolean previousYear = true;
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPaperCode() { return paperCode; }
    public void setPaperCode(String paperCode) { this.paperCode = paperCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTitleTamil() { return titleTamil; }
    public void setTitleTamil(String titleTamil) { this.titleTamil = titleTamil; }
    public String getExamGroup() { return examGroup; }
    public void setExamGroup(String examGroup) { this.examGroup = examGroup; }
    public Integer getYear() { return year; }
    public void setYear(Integer year) { this.year = year; }
    public int getQuestionCount() { return questionCount; }
    public void setQuestionCount(int questionCount) { this.questionCount = questionCount; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public List<String> getLanguagesAvailable() { return languagesAvailable; }
    public void setLanguagesAvailable(List<String> languagesAvailable) { this.languagesAvailable = languagesAvailable != null ? languagesAvailable : new ArrayList<>(); }
    public List<String> getQuestionIds() { return questionIds; }
    public void setQuestionIds(List<String> questionIds) { this.questionIds = questionIds != null ? questionIds : new ArrayList<>(); }
    public boolean isPreviousYear() { return previousYear; }
    public void setPreviousYear(boolean previousYear) { this.previousYear = previousYear; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
