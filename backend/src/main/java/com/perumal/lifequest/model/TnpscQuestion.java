package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "tnpsc_question_bank")
@CompoundIndexes({
        @CompoundIndex(name = "tnpsc_q_grp_yr_lang_idx", def = "{'examGroup': 1, 'year': 1, 'language': 1}"),
        @CompoundIndex(name = "tnpsc_q_grp_subj_topic_idx", def = "{'examGroup': 1, 'subject': 1, 'topic': 1, 'language': 1}"),
        @CompoundIndex(name = "tnpsc_q_qid_lang_idx", def = "{'questionId': 1, 'language': 1}", unique = true)
})
public class TnpscQuestion {

    @Id
    private String id;

    @Indexed
    private String questionId;
    @Indexed
    private String examGroup; // GROUP_1, GROUP_2, GROUP_2A, GROUP_4, OTHERS
    @Indexed
    private String subject;
    @Indexed
    private String topic;
    private String subtopic;
    @Indexed
    private Integer year;
    @Indexed
    private String language; // EN, TA

    private String questionText;
    private List<String> options = new ArrayList<>();
    private int correctAnswerIndex;
    private String explanation;
    private List<String> optionExplanations = new ArrayList<>();

    /** OFFICIAL_STYLE_BANK, PREVIOUS_YEAR_CURATED, GEMINI_AI, RULE_BASED_FALLBACK */
    private String source = "OFFICIAL_STYLE_BANK";
    /** VERIFIED, AI_PRACTICE_CACHED, NEEDS_REVIEW */
    private String verificationStatus = "VERIFIED";
    /** EASY, MEDIUM, HARD */
    private String difficulty = "MEDIUM";
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getQuestionId() { return questionId; }
    public void setQuestionId(String questionId) { this.questionId = questionId; }
    public String getExamGroup() { return examGroup; }
    public void setExamGroup(String examGroup) { this.examGroup = examGroup; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getSubtopic() { return subtopic; }
    public void setSubtopic(String subtopic) { this.subtopic = subtopic; }
    public Integer getYear() { return year; }
    public void setYear(Integer year) { this.year = year; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }
    public List<String> getOptions() { return options; }
    public void setOptions(List<String> options) { this.options = options != null ? options : new ArrayList<>(); }
    public int getCorrectAnswerIndex() { return correctAnswerIndex; }
    public void setCorrectAnswerIndex(int correctAnswerIndex) { this.correctAnswerIndex = correctAnswerIndex; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public List<String> getOptionExplanations() { return optionExplanations; }
    public void setOptionExplanations(List<String> optionExplanations) { this.optionExplanations = optionExplanations != null ? optionExplanations : new ArrayList<>(); }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
