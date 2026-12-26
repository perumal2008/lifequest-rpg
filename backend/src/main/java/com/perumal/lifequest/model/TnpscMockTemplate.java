package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Document(collection = "tnpsc_mock_templates")
public class TnpscMockTemplate {

    @Id
    private String id;
    @Indexed(unique = true)
    private String templateCode;
    private String title;
    private String description;
    @Indexed
    private String examGroup;
    private int questionCount;
    private int durationMinutes;
    private boolean singleCorrect = true;
    private int optionsPerQuestion = 4;
    private List<String> languagesAvailable = new ArrayList<>();
    private Map<String, Integer> subjectDistribution = new LinkedHashMap<>();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getExamGroup() { return examGroup; }
    public void setExamGroup(String examGroup) { this.examGroup = examGroup; }
    public int getQuestionCount() { return questionCount; }
    public void setQuestionCount(int questionCount) { this.questionCount = questionCount; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public boolean isSingleCorrect() { return singleCorrect; }
    public void setSingleCorrect(boolean singleCorrect) { this.singleCorrect = singleCorrect; }
    public int getOptionsPerQuestion() { return optionsPerQuestion; }
    public void setOptionsPerQuestion(int optionsPerQuestion) { this.optionsPerQuestion = optionsPerQuestion; }
    public List<String> getLanguagesAvailable() { return languagesAvailable; }
    public void setLanguagesAvailable(List<String> languagesAvailable) { this.languagesAvailable = languagesAvailable != null ? languagesAvailable : new ArrayList<>(); }
    public Map<String, Integer> getSubjectDistribution() { return subjectDistribution; }
    public void setSubjectDistribution(Map<String, Integer> subjectDistribution) { this.subjectDistribution = subjectDistribution != null ? subjectDistribution : new LinkedHashMap<>(); }
}
