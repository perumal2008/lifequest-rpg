package com.perumal.lifequest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perumal.lifequest.model.TnpscExamSession;
import com.perumal.lifequest.model.TnpscQuestion;
import com.perumal.lifequest.repository.*;
import com.perumal.lifequest.service.GeminiQuestionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class TnpscExamEngineTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TnpscExamSessionRepository sessionRepository;
    @Autowired private TnpscUserAnswerRepository answerRepository;
    @Autowired private TnpscExamResultRepository resultRepository;
    @Autowired private UserAccountRepository userAccountRepository;
    @Autowired private XpTransactionRepository xpTransactionRepository;
    @Autowired private GeminiQuestionService geminiQuestionService;

    private String user1Token;
    private String user1Id;
    private String user2Token;

    @BeforeEach
    void setup() throws Exception {
        resultRepository.deleteAll();
        answerRepository.deleteAll();
        sessionRepository.deleteAll();
        userAccountRepository.deleteAll();
        xpTransactionRepository.deleteAll();

        MvcResult r1 = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"tnpsc1@lifequest.app\",\"password\":\"StrongPass123!\",\"playerName\":\"TnpscOne\"}"))
                .andExpect(status().isCreated()).andReturn();
        Map<?, ?> d1 = (Map<?, ?>) objectMapper.readValue(r1.getResponse().getContentAsString(), Map.class).get("data");
        user1Token = (String) d1.get("accessToken");
        user1Id = (String) d1.get("userId");

        MvcResult r2 = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"tnpsc2@lifequest.app\",\"password\":\"StrongPass123!\",\"playerName\":\"TnpscTwo\"}"))
                .andExpect(status().isCreated()).andReturn();
        Map<?, ?> d2 = (Map<?, ?>) objectMapper.readValue(r2.getResponse().getContentAsString(), Map.class).get("data");
        user2Token = (String) d2.get("accessToken");
    }

    @Test
    void group4FullMockExam_hidesKeys_persistsAnswers_enforcesAuth_andCalculatesScore() throws Exception {
        // 1. Overview & papers
        mockMvc.perform(get("/api/tnpsc/exams").header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groups.length()").value(5))
                .andExpect(jsonPath("$.papers.length()").isNumber());

        // 2. Create Group 4 200-question 180-minute session
        MvcResult createRes = mockMvc.perform(post("/api/tnpsc/sessions")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"EXAM\",\"templateId\":\"MOCK_GROUP_4\",\"language\":\"EN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.session.totalQuestions").value(200))
                .andExpect(jsonPath("$.session.durationMinutes").value(180))
                .andExpect(jsonPath("$.questions[0].correctAnswerIndex").doesNotExist())
                .andReturn();

        Map<?, ?> sessPayload = objectMapper.readValue(createRes.getResponse().getContentAsString(), Map.class);
        String sessionId = (String) ((Map<?, ?>) sessPayload.get("session")).get("id");
        String q0Id = (String) ((Map<?, ?>) ((List<?>) sessPayload.get("questions")).get(0)).get("questionId");

        // 3. Another user cannot access this session
        mockMvc.perform(get("/api/tnpsc/sessions/" + sessionId)
                        .header("Authorization", "Bearer " + user2Token))
                .andExpect(status().isForbidden());

        // 4. Save answer & mark for review
        mockMvc.perform(post("/api/tnpsc/sessions/" + sessionId + "/answers")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\":\"" + q0Id + "\",\"selectedOptionIndex\":2,\"currentQuestionIndex\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer.paletteStatus").value("ANSWERED"));

        mockMvc.perform(post("/api/tnpsc/sessions/" + sessionId + "/review")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\":\"" + q0Id + "\",\"markedForReview\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer.paletteStatus").value("ANSWERED_AND_MARKED"));

        // 5. Submit exam & verify duplicate submission returns locked result without duplicating XP
        mockMvc.perform(post("/api/tnpsc/sessions/" + sessionId + "/submit")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuestions").value(200))
                .andExpect(jsonPath("$.correctCount").value(1))
                .andExpect(jsonPath("$.totalMarks").value(1.5));

        mockMvc.perform(post("/api/tnpsc/sessions/" + sessionId + "/submit")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correctCount").value(1));

        // 6. Locked session rejects new answers
        mockMvc.perform(post("/api/tnpsc/sessions/" + sessionId + "/answers")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\":\"" + q0Id + "\",\"selectedOptionIndex\":1}"))
                .andExpect(status().isConflict());

        long xpCount = xpTransactionRepository.findAll().stream()
                .filter(tx -> user1Id.equals(tx.getUserId()))
                .count();
        assertThat(xpCount).isEqualTo(1);
    }

    @Test
    void expiredSession_autoSubmitsOnAccess() throws Exception {
        MvcResult createRes = mockMvc.perform(post("/api/tnpsc/sessions")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"EXAM\",\"paperId\":\"PYQ_GROUP_4_2025\",\"language\":\"TA\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String sessionId = (String) ((Map<?, ?>) objectMapper.readValue(createRes.getResponse().getContentAsString(), Map.class).get("session")).get("id");

        TnpscExamSession sess = sessionRepository.findById(sessionId).orElseThrow();
        sess.setExpiresAt(Instant.now().minusSeconds(30));
        sessionRepository.save(sess);

        mockMvc.perform(get("/api/tnpsc/sessions/" + sessionId)
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.session.status").value("AUTO_SUBMITTED"));
    }

    @Test
    void practiceMode_andGeminiValidation_workWithoutRealApiQuota() throws Exception {
        // Practice session returns immediate feedback
        MvcResult pRes = mockMvc.perform(post("/api/tnpsc/sessions")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"PRACTICE\",\"paperId\":\"PYQ_GROUP_4_2024\",\"language\":\"EN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.session.mode").value("PRACTICE"))
                .andReturn();

        Map<?, ?> payload = objectMapper.readValue(pRes.getResponse().getContentAsString(), Map.class);
        String sessionId = (String) ((Map<?, ?>) payload.get("session")).get("id");
        String q0Id = (String) ((Map<?, ?>) ((List<?>) payload.get("questions")).get(0)).get("questionId");

        mockMvc.perform(post("/api/tnpsc/sessions/" + sessionId + "/answers")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionId\":\"" + q0Id + "\",\"selectedOptionIndex\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.practiceFeedback.isCorrect").value(true))
                .andExpect(jsonPath("$.practiceFeedback.explanation").isNotEmpty());

        // Validate Gemini JSON parser directly & fallback generation
        String validJson = "[{\"questionText\":\"Which Schedule lists Panchayati Raj?\",\"options\":[\"9th\",\"10th\",\"11th\",\"12th\"],\"correctAnswerIndex\":2,\"explanation\":\"11th Schedule covers Panchayats.\"}]";
        List<TnpscQuestion> parsed = geminiQuestionService.parseAndValidateBatch(validJson, "GROUP_4", "Indian Polity", "Panchayati Raj", "MEDIUM", "EN");
        assertThat(parsed).hasSize(1);
        assertThat(parsed.get(0).getSource()).isEqualTo("GEMINI_AI");

        // Offline fallback works when Gemini is disabled
        mockMvc.perform(post("/api/tnpsc/practice/generate")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examGroup\":\"GROUP_4\",\"subject\":\"General Studies\",\"topic\":\"Unique Fallback Topic\",\"difficulty\":\"EASY\",\"language\":\"EN\",\"count\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(3));
    }
}
