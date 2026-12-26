package com.perumal.lifequest.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "tnpsc_user_answers")
@CompoundIndexes({
        @CompoundIndex(name = "tnpsc_ans_sess_q_idx", def = "{'sessionId': 1, 'questionId': 1}", unique = true)
})
public class TnpscUserAnswer {

    @Id
    private String id;
    @Indexed
    private String sessionId;
    @Indexed
    private String userId;
    @Indexed
    private String questionId;
    private Integer selectedOptionIndex;
    private boolean markedForReview = false;
    private boolean visited = false;
    /** NOT_VISITED, ANSWERED, NOT_ANSWERED, MARKED_FOR_REVIEW, ANSWERED_AND_MARKED */
    private String paletteStatus = "NOT_VISITED";
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getQuestionId() { return questionId; }
    public void setQuestionId(String questionId) { this.questionId = questionId; }
    public Integer getSelectedOptionIndex() { return selectedOptionIndex; }
    public void setSelectedOptionIndex(Integer selectedOptionIndex) { this.selectedOptionIndex = selectedOptionIndex; }
    public boolean isMarkedForReview() { return markedForReview; }
    public void setMarkedForReview(boolean markedForReview) { this.markedForReview = markedForReview; }
    public boolean isVisited() { return visited; }
    public void setVisited(boolean visited) { this.visited = visited; }
    public String getPaletteStatus() { return paletteStatus; }
    public void setPaletteStatus(String paletteStatus) { this.paletteStatus = paletteStatus; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
