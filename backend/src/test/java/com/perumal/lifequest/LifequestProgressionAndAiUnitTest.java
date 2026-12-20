package com.perumal.lifequest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.perumal.lifequest.config.SeedDataInitializer;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.service.AttributeService;
import com.perumal.lifequest.service.XpLedgerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LifequestProgressionAndAiUnitTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private MongoTemplate mongoTemplate;
    @Autowired private SeedDataInitializer seedDataInitializer;
    @Autowired private XpLedgerService xpLedgerService;
    @Autowired private AttributeService attributeService;

    private String userId;
    private String token;

    @BeforeEach
    void setup() throws Exception {
        for (String name : mongoTemplate.getCollectionNames()) {
            mongoTemplate.dropCollection(name);
        }
        seedDataInitializer.seedSkills();
        seedDataInitializer.seedAchievements();

        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerName\":\"Kavya\",\"email\":\"kavya@example.com\",\"password\":\"StrongPass123!\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode data = objectMapper.readTree(res.getResponse().getContentAsString()).get("data");
        userId = data.get("userId").asText();
        token = data.get("accessToken").asText();
    }

    @Test
    void levelProgressionReachesLearnerAt2500XpAndTriggersLevelUpNotification() throws Exception {
        // 500 XP per level: 2500 XP -> Level 6 (Learner)
        xpLedgerService.awardVerifiedXp(userId, null, "act-1", Enums.ActivityCategory.PROJECT, 2500L,
                "Shipped complete production project milestone with full tests", "sync-lvl-1", "Capstone");

        mockMvc.perform(get("/api/player/stats").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.level").value(6))
                .andExpect(jsonPath("$.data.rank").value("Learner"))
                .andExpect(jsonPath("$.data.currentLevelXp").value(0))
                .andExpect(jsonPath("$.data.xpForNextLevel").value(500));

        // Notification created for level-up
        MvcResult notifRes = mockMvc.perform(get("/api/notifications").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode items = objectMapper.readTree(notifRes.getResponse().getContentAsString()).get("data").get("items");
        assertThat(items.size()).isGreaterThanOrEqualTo(1);
        assertThat(items.get(0).get("type").asText()).isEqualTo("LEVEL_UP");

        // Audited negative adjustment reduces XP cleanly without deleting ledger history
        xpLedgerService.recordAuditedAdjustment(userId, -200L, "Corrected duplicate manual entry");
        mockMvc.perform(get("/api/player/stats").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalXp").value(2300))
                .andExpect(jsonPath("$.data.level").value(5))
                .andExpect(jsonPath("$.data.rank").value("Beginner"));
    }

    @Test
    void aiMissionsEvaluationAndAttributeApprovalRequireEvidence() throws Exception {
        // Propose AI attribute update -> score stays null until approved with evidence
        attributeService.proposeAiRecommendation(userId, Enums.AttributeKey.CYBERSECURITY, 62,
                "Completed OWASP security labs", "Provide lab screenshots or writeup summary");

        mockMvc.perform(post("/api/player/attributes/CYBERSECURITY/approve-ai")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evidence\":\"ok\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/player/attributes/CYBERSECURITY/approve-ai")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evidence\":\"Completed Juice Shop BOLA & XSS remediation notes\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentScore").value(62))
                .andExpect(jsonPath("$.data.status").value("VERIFIED"));

        mockMvc.perform(put("/api/missions/preferences")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"selectedSkillTrees\":[\"CYBERSECURITY\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.saved").value(true));

        // AI generate missions saves validated skill-linked AVAILABLE missions
        mockMvc.perform(post("/api/ai/generate-missions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"learningMode\":\"CYBERSECURITY\",\"focusTopic\":\"OWASP BOLA\",\"count\":2,\"saveToBoard\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.savedMissions.length()").value(2));

        // AI evaluate answer never directly awards XP
        mockMvc.perform(post("/api/ai/evaluate-answer")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"learningMode\":\"PROGRAMMING\",\"promptOrProblem\":\"Two Sum\",\"userSubmission\":\"Use a hash map for O(n) lookup\",\"hintsOnly\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.xpAwarded").value(0));

        // AI progress analysis works with rule-based fallback
        mockMvc.perform(post("/api/ai/analyse-progress")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fallbackUsed").value(true));
    }

    @Test
    void skillQuestPreferencesGenerateOnlyFromExistingTreesAndPreventDuplicates() throws Exception {
        mockMvc.perform(put("/api/missions/preferences")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"selectedSkillTrees\":[\"CYBERSECURITY\",\"APTITUDE\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.saved").value(true));

        MvcResult first = mockMvc.perform(post("/api/missions/generate-selected")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode firstData = objectMapper.readTree(first.getResponse().getContentAsString()).get("data");
        assertThat(firstData.size()).isGreaterThan(0);
        assertThat(firstData.size()).isLessThanOrEqualTo(6);
        for (JsonNode mission : firstData) {
            assertThat(mission.get("skillTreeCategory").asText()).isIn("CYBERSECURITY", "APTITUDE");
            assertThat(mission.get("skillCode").asText()).isNotBlank();
        }

        MvcResult second = mockMvc.perform(post("/api/missions/generate-selected")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode secondData = objectMapper.readTree(second.getResponse().getContentAsString()).get("data");
        assertThat(secondData.size()).isEqualTo(0);

        mockMvc.perform(put("/api/missions/preferences")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"selectedSkillTrees\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.saved").value(true));

        mockMvc.perform(get("/api/missions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isEmpty());
    }

    @Test
    void verifiedSkillQuestCompletionAwardsXpOnlyOnce() throws Exception {
        mockMvc.perform(put("/api/missions/preferences")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"selectedSkillTrees\":[\"APTITUDE\"]}"))
                .andExpect(status().isOk());

        MvcResult generated = mockMvc.perform(post("/api/missions/generate-selected")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode missions = objectMapper.readTree(generated.getResponse().getContentAsString()).get("data");
        String missionId = missions.get(0).get("id").asText();

        mockMvc.perform(post("/api/missions/" + missionId + "/complete")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evidence\":\"Planning notes are not completion evidence\",\"learningOutcome\":\"No verified deliverable yet\",\"durationMinutesSpent\":30,\"clientSyncId\":\"quest-before-start\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/missions/" + missionId + "/activate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        String completion = "{\"evidence\":\"Solved 25 timed quantitative problems with 80 percent accuracy\",\"learningOutcome\":\"Improved percentage and ratio shortcut accuracy\",\"durationMinutesSpent\":45,\"clientSyncId\":\"quest-complete-1\"}";
        mockMvc.perform(post("/api/missions/" + missionId + "/complete")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(completion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.xpTransaction.xpAmount").isNumber());

        mockMvc.perform(post("/api/missions/" + missionId + "/complete")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(completion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.duplicateSynced").value(true));
    }
}
