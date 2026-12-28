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
        @CompoundIndex(name = "tnpsc_q_origin_verif_idx", def = "{'questionOrigin': 1, 'verificationStatus': 1}"),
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
    private String unit;
    @Indexed
    private String topic;
    private String subtopic;
    private String learningObjective;

    @Indexed
    private Integer year;
    private String paperCode;
    private Integer originalQuestionNumber;
    private String sourceReference;
    private Integer pageNumber;

    @Indexed
    private String language; // EN, TA

    private String questionText;
    private List<String> options = new ArrayList<>();
    private int correctAnswerIndex;
    private String explanation;
    private String hint;
    private List<String> optionExplanations = new ArrayList<>();

    /** OFFICIAL_PREVIOUS_YEAR, VERIFIED_REFERENCE_QUESTION, AI_GENERATED, MANUALLY_CREATED */
    @Indexed
    private String questionOrigin = "VERIFIED_REFERENCE_QUESTION";
    /** Legacy alias kept for backward compatibility */
    private String source = "VERIFIED_REFERENCE_QUESTION";
    /** UNVERIFIED, SOURCE_VERIFIED, ANSWER_KEY_VERIFIED, REVIEW_REQUIRED, AI_PRACTICE_CACHED, VERIFIED */
    @Indexed
    private String verificationStatus = "SOURCE_VERIFIED";
    /** FACTUAL, CONCEPTUAL, APPLICATION, COMPARISON, CHRONOLOGY, CAUSE_EFFECT, NUMERICAL, LOGICAL_REASONING, ASSERTION_REASON */
    private String questionType = "CONCEPTUAL";
    /** EASY, MEDIUM, HARD */
    private String difficulty = "MEDIUM";

    @Indexed
    private String contentFingerprint;
    private String semanticSignature;
    private int version = 1;
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getQuestionId() { return questionId; }
    public void setQuestionId(String questionId) { this.questionId = questionId; }
    public String getExamGroup() { return examGroup; }
    public void setExamGroup(String examGroup) { this.examGroup = examGroup; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getSubtopic() { return subtopic; }
    public void setSubtopic(String subtopic) { this.subtopic = subtopic; }
    public String getLearningObjective() { return learningObjective; }
    public void setLearningObjective(String learningObjective) { this.learningObjective = learningObjective; }
    public Integer getYear() { return year; }
    public void setYear(Integer year) { this.year = year; }
    public String getPaperCode() { return paperCode; }
    public void setPaperCode(String paperCode) { this.paperCode = paperCode; }
    public Integer getOriginalQuestionNumber() { return originalQuestionNumber; }
    public void setOriginalQuestionNumber(Integer originalQuestionNumber) { this.originalQuestionNumber = originalQuestionNumber; }
    public String getSourceReference() { return sourceReference; }
    public void setSourceReference(String sourceReference) { this.sourceReference = sourceReference; }
    public Integer getPageNumber() { return pageNumber; }
    public void setPageNumber(Integer pageNumber) { this.pageNumber = pageNumber; }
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
    public String getHint() { return hint; }
    public void setHint(String hint) { this.hint = hint; }
    public List<String> getOptionExplanations() { return optionExplanations; }
    public void setOptionExplanations(List<String> optionExplanations) { this.optionExplanations = optionExplanations != null ? optionExplanations : new ArrayList<>(); }
    public String getQuestionOrigin() { return questionOrigin; }
    public void setQuestionOrigin(String questionOrigin) { this.questionOrigin = questionOrigin; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }
    public String getQuestionType() { return questionType; }
    public void setQuestionType(String questionType) { this.questionType = questionType; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public String getContentFingerprint() { return contentFingerprint; }
    public void setContentFingerprint(String contentFingerprint) { this.contentFingerprint = contentFingerprint; }
    public String getSemanticSignature() { return semanticSignature; }
    public void setSemanticSignature(String semanticSignature) { this.semanticSignature = semanticSignature; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
