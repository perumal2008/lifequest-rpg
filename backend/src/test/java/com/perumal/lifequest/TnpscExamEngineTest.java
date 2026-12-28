package com.perumal.lifequest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perumal.lifequest.model.QuestionGenerationJob;
import com.perumal.lifequest.model.TnpscExamSession;
import com.perumal.lifequest.model.TnpscQuestion;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.repository.*;
import com.perumal.lifequest.service.GeminiQuestionService;
import com.perumal.lifequest.service.TnpscQuestionSelectionService;
import com.perumal.lifequest.service.TnpscSyllabusService;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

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
    @Autowired private UserQuestionHistoryRepository historyRepository;
    @Autowired private TopicPerformanceRepository topicPerformanceRepository;
    @Autowired private QuestionGenerationJobRepository jobRepository;
    @Autowired private UserAccountRepository userAccountRepository;
    @Autowired private XpTransactionRepository xpTransactionRepository;
    @Autowired private GeminiQuestionService geminiQuestionService;
    @Autowired private TnpscQuestionSelectionService selectionService;
    @Autowired private TnpscSyllabusService syllabusService;

    private String user1Token;
    private String user1Id;
    private String user2Token;
    private String adminToken;

    @BeforeEach
    void setup() throws Exception {
        resultRepository.deleteAll();
        answerRepository.deleteAll();
        sessionRepository.deleteAll();
        historyRepository.deleteAll();
        topicPerformanceRepository.deleteAll();
        jobRepository.deleteAll();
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

        MvcResult rAdmin = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin_tnpsc@lifequest.app\",\"password\":\"StrongPass123!\",\"playerName\":\"TnpscAdmin\"}"))
                .andExpect(status().isCreated()).andReturn();
        Map<?, ?> dAdmin = (Map<?, ?>) objectMapper.readValue(rAdmin.getResponse().getContentAsString(), Map.class).get("data");
        String adminId = (String) dAdmin.get("userId");
        UserAccount adminAcc = userAccountRepository.findById(adminId).orElseThrow();
        adminAcc.setRole("ADMIN");
        userAccountRepository.save(adminAcc);
        adminToken = (String) dAdmin.get("accessToken");
    }

    @Test
    void syllabus_verifiedBank_sessionAuth_andTopicPerformancePersistence() throws Exception {
        // 1. Official Group 4 syllabus endpoint
        mockMvc.perform(get("/api/tnpsc/syllabus").header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.examGroup").value("GROUP_4"))
                .andExpect(jsonPath("$.subjects.length()").value(4));

        // 2. Create Group 4 mock session from distinct verified bank (never repeating Qs)
        MvcResult createRes = mockMvc.perform(post("/api/tnpsc/sessions")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"EXAM\",\"templateId\":\"MOCK_GROUP_4\",\"language\":\"EN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.session.durationMinutes").value(180))
                .andExpect(jsonPath("$.questions[0].correctAnswerIndex").doesNotExist())
                .andReturn();

        Map<?, ?> sessPayload = objectMapper.readValue(createRes.getResponse().getContentAsString(), Map.class);
        String sessionId = (String) ((Map<?, ?>) sessPayload.get("session")).get("id");
        List<?> qs = (List<?>) sessPayload.get("questions");
        assertThat(qs.size()).isGreaterThanOrEqualTo(25);
        String q0Id = (String) ((Map<?, ?>) qs.get(0)).get("questionId");

        // 3. Another user gets 403 Forbidden
        mockMvc.perform(get("/api/tnpsc/sessions/" + sessionId)
                        .header("Authorization", "Bearer " + user2Token))
                .andExpect(status().isForbidden());

        // 4. Save answer, mark for review, and submit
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

        mockMvc.perform(post("/api/tnpsc/sessions/" + sessionId + "/submit")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correctCount").value(1));

        // Duplicate submit returns locked result with single XP award
        mockMvc.perform(post("/api/tnpsc/sessions/" + sessionId + "/submit")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk());

        assertThat(xpTransactionRepository.findAll().stream().filter(tx -> user1Id.equals(tx.getUserId())).count()).isEqualTo(1);
        assertThat(historyRepository.findByUserIdOrderByLastServedAtDesc(user1Id)).isNotEmpty();

        // Performance endpoint reflects recorded attempt
        mockMvc.perform(get("/api/tnpsc/performance").header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuizzesCompleted").value(1));
    }

    @Test
    void previousYearSeparation_adminImport_duplicatePrevention_andAutoSubmit() throws Exception {
        // 1. Ordinary user cannot access admin import
        mockMvc.perform(post("/api/tnpsc/admin/questions/import")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"questionText\":\"Test\",\"options\":[\"A\",\"B\",\"C\",\"D\"],\"correctAnswerIndex\":0,\"explanation\":\"Exp\"}]"))
                .andExpect(status().isForbidden());

        // 2. Unverified/missing-provenance PYQ is rejected by admin import
        mockMvc.perform(post("/api/tnpsc/admin/questions/import")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"questionOrigin\":\"OFFICIAL_PREVIOUS_YEAR\",\"questionText\":\"Sample PYQ without year\",\"options\":[\"A\",\"B\",\"C\",\"D\"],\"correctAnswerIndex\":0,\"explanation\":\"Exp\"}]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(0))
                .andExpect(jsonPath("$.errors.length()").value(1));

        // 3. Valid PYQ import succeeds and duplicate import is skipped
        String validPyqPayload = "[{\"questionId\":\"PYQ-2024-Q1\",\"questionOrigin\":\"OFFICIAL_PREVIOUS_YEAR\",\"examGroup\":\"GROUP_4\",\"year\":2024,\"paperCode\":\"PYQ_GROUP_4_2024\",\"originalQuestionNumber\":1,\"sourceReference\":\"TNPSC Group IV 2024 Official Booklet A p.1\",\"subject\":\"General Studies\",\"topic\":\"Indian Polity\",\"questionText\":\"Which Schedule of the Constitution deals with Panchayati Raj?\",\"options\":[\"9th\",\"10th\",\"11th\",\"12th\"],\"correctAnswerIndex\":2,\"explanation\":\"The 11th Schedule lists 29 Panchayat powers.\",\"language\":\"EN\"}]";
        mockMvc.perform(post("/api/tnpsc/admin/questions/import")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPyqPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(1));

        mockMvc.perform(post("/api/tnpsc/admin/questions/import")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPyqPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicatesSkipped").value(1));

        // 4. Previous-year endpoint returns ONLY OFFICIAL_PREVIOUS_YEAR
        mockMvc.perform(get("/api/tnpsc/questions/previous-year?year=2024")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.questions[0].questionOrigin").value("OFFICIAL_PREVIOUS_YEAR"));

        // 5. Expired session auto-submits cleanly
        MvcResult pRes = mockMvc.perform(post("/api/tnpsc/sessions")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"EXAM\",\"paperId\":\"PYQ_GROUP_4_2024\",\"language\":\"EN\"}"))
                .andExpect(status().isOk()).andReturn();
        String sid = (String) ((Map<?, ?>) objectMapper.readValue(pRes.getResponse().getContentAsString(), Map.class).get("session")).get("id");
        TnpscExamSession sess = sessionRepository.findById(sid).orElseThrow();
        sess.setExpiresAt(Instant.now().minusSeconds(30));
        sessionRepository.save(sess);

        mockMvc.perform(get("/api/tnpsc/sessions/" + sid).header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.session.status").value("AUTO_SUBMITTED"));
    }

    @Test
    void semanticDuplicateDetection_andGeminiRepairPipeline_enforceExactCounts() throws Exception {
        // 1. Semantic near-duplicate detection (Maurya Empire vs Mauryan dynasty)
        TnpscQuestion q1 = new TnpscQuestion();
        q1.setQuestionText("Who founded the Maurya Empire?");
        TnpscQuestion q2 = new TnpscQuestion();
        q2.setQuestionText("Who established the Mauryan dynasty?");
        TnpscQuestion q3 = new TnpscQuestion();
        q3.setQuestionText("Which ruler issued the major rock edicts?");

        assertThat(selectionService.isNearDuplicateOfAny(q2, List.of(q1))).isTrue();
        assertThat(selectionService.isNearDuplicateOfAny(q3, List.of(q1))).isFalse();

        // 2. Gemini 10-question pipeline with duplicate rejection + repair recovery (mocked supplier, 0 real API calls)
        List<String> plan10 = syllabusService.buildCoveragePlan("General Studies", "Indus Valley Civilization", 10);
        AtomicInteger roundCounter = new AtomicInteger(0);
        QuestionGenerationJob job = new QuestionGenerationJob();

        List<TnpscQuestion> result10 = geminiQuestionService.generateAndRepairWithSupplier(
                "GROUP_4", "General Studies", "Indus Valley Civilization", "MEDIUM", "EN",
                plan10, List.of(), List.of(), job,
                (missingObjectives, exclusions) -> {
                    int r = roundCounter.getAndIncrement();
                    List<Map<String, Object>> batch = new ArrayList<>();
                    if (r == 0) {
                        // Return 9 distinct + 1 duplicate of item 0
                        for (int i = 0; i < 9; i++) {
                            batch.add(Map.of(
                                    "questionText", "IVC Distinct Question about " + missingObjectives.get(i) + " #" + i,
                                    "options", List.of("Opt A" + i, "Opt B" + i, "Opt C" + i, "Opt D" + i),
                                    "correctAnswerIndex", i % 4,
                                    "explanation", "Verified explanation for objective " + i,
                                    "learningObjective", missingObjectives.get(i)
                            ));
                        }
                        // Intentional duplicate of #0
                        batch.add(Map.of(
                                "questionText", "IVC Distinct Question about " + missingObjectives.get(0) + " #0",
                                "options", List.of("Opt A0", "Opt B0", "Opt C0", "Opt D0"),
                                "correctAnswerIndex", 0,
                                "explanation", "Dup",
                                "learningObjective", missingObjectives.get(0)
                        ));
                    } else {
                        // Repair round supplies the missing 10th distinct question
                        batch.add(Map.of(
                                "questionText", "IVC Repaired Question covering " + missingObjectives.get(0) + " #9",
                                "options", List.of("Rep A", "Rep B", "Rep C", "Rep D"),
                                "correctAnswerIndex", 2,
                                "explanation", "Repaired explanation for objective 9",
                                "learningObjective", missingObjectives.get(0)
                        ));
                    }
                    return objectMapper.writeValueAsString(batch);
                }
        );

        assertThat(result10).hasSize(10);
        assertThat(job.getRepairAttempts()).isGreaterThanOrEqualTo(1);
    }
}
