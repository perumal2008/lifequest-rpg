package com.perumal.lifequest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.perumal.lifequest.config.SeedDataInitializer;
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
class LifequestCoreIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private MongoTemplate mongoTemplate;
    @Autowired private SeedDataInitializer seedDataInitializer;

    @BeforeEach
    void cleanDatabase() {
        for (String name : mongoTemplate.getCollectionNames()) {
            mongoTemplate.dropCollection(name);
        }
        seedDataInitializer.ensureXpSyncPartialIndex();
        seedDataInitializer.seedSkills();
        seedDataInitializer.seedAchievements();
    }

    @Test
    void multipleOnlineCompletionsWithoutClientSyncIdSucceedForSameUser() throws Exception {
        String tok = registerUser("MultiHero", "multi@example.com", "StrongPass123!").get("accessToken").asText();

        String m1Body = """
                {
                  "title": "Mission One Without SyncId",
                  "category": "DAILY",
                  "description": "First online completion",
                  "difficulty": "EASY",
                  "objective": "Verify no null syncId collision",
                  "activityCategory": "STUDY",
                  "completionCriteria": "Summary notes",
                  "evidenceRequirements": "Notes"
                }
                """;
        String m2Body = """
                {
                  "title": "Mission Two Without SyncId",
                  "category": "DAILY",
                  "description": "Second online completion",
                  "difficulty": "EASY",
                  "objective": "Verify multiple null clientSyncId transactions allowed",
                  "activityCategory": "STUDY",
                  "completionCriteria": "Summary notes",
                  "evidenceRequirements": "Notes"
                }
                """;

        String id1 = objectMapper.readTree(mockMvc.perform(post("/api/missions")
                        .header("Authorization", "Bearer " + tok)
                        .contentType(MediaType.APPLICATION_JSON).content(m1Body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("data").get("id").asText();
        String id2 = objectMapper.readTree(mockMvc.perform(post("/api/missions")
                        .header("Authorization", "Bearer " + tok)
                        .contentType(MediaType.APPLICATION_JSON).content(m2Body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("data").get("id").asText();

        mockMvc.perform(post("/api/missions/" + id1 + "/activate")
                        .header("Authorization", "Bearer " + tok))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/missions/" + id2 + "/activate")
                        .header("Authorization", "Bearer " + tok))
                .andExpect(status().isOk());

        String completeNoSync = "{\"evidence\":\"Completed first session notes thoroughly\",\"learningOutcome\":\"Verified core concept\"}";
        mockMvc.perform(post("/api/missions/" + id1 + "/complete")
                        .header("Authorization", "Bearer " + tok)
                        .contentType(MediaType.APPLICATION_JSON).content(completeNoSync))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/missions/" + id2 + "/complete")
                        .header("Authorization", "Bearer " + tok)
                        .contentType(MediaType.APPLICATION_JSON).content(completeNoSync))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/player/stats").header("Authorization", "Bearer " + tok))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedMissions").value(2));
    }

    private JsonNode registerUser(String name, String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(java.util.Map.of(
                "playerName", name, "email", email, "password", password
        ));
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("data");
    }

    @Test
    void registrationInitializesUnknownAttributesAndZeroXpAndSeparatesReportedClaims() throws Exception {
        JsonNode auth = registerUser("Arjun", "arjun@example.com", "StrongPass123!");
        String token = auth.get("accessToken").asText();

        mockMvc.perform(get("/api/player/profile").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.profile.level").value(1))
                .andExpect(jsonPath("$.data.profile.totalXp").value(0));

        MvcResult attrRes = mockMvc.perform(get("/api/player/attributes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode attrs = objectMapper.readTree(attrRes.getResponse().getContentAsString()).get("data");
        assertThat(attrs.size()).isEqualTo(com.perumal.lifequest.model.Enums.AttributeKey.values().length);
        assertThat(attrs.get(0).get("status").asText()).isEqualTo("UNKNOWN");
        assertThat(attrs.get(0).get("currentScore").isNull()).isTrue();

        // Onboarding with a historical claim must keep 0 XP and mark claim USER_REPORTED
        String onboardBody = """
                {
                  "education": "B.Tech CSE",
                  "technicalInterests": ["Cybersecurity", "Spring Boot"],
                  "availableDailyMinutes": 90,
                  "reportedAchievements": [
                    { "title": "Hackathon Finalist 2025", "category": "PROJECT", "description": "Built prototype" }
                  ]
                }
                """;
        mockMvc.perform(post("/api/player/onboarding")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(onboardBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.profile.totalXp").value(0))
                .andExpect(jsonPath("$.data.profile.userReportedAchievements[0].verificationState").value("USER_REPORTED"))
                .andExpect(jsonPath("$.data.onboardingCompleted").value(true));
    }

    @Test
    void enforcesUserIsolationAndPreventsXpTamperingAndDuplicateCompletions() throws Exception {
        String tokenA = registerUser("UserA", "usera@example.com", "StrongPass123!").get("accessToken").asText();
        String tokenB = registerUser("UserB", "userb@example.com", "StrongPass123!").get("accessToken").asText();

        // Create mission trying to spoof 99999 XP on EASY difficulty -> capped at 30 XP
        String createMissionBody = """
                {
                  "title": "Implement Binary Search with Unit Tests",
                  "category": "DAILY",
                  "description": "Write iterative binary search and verify edge cases",
                  "difficulty": "EASY",
                  "objective": "Pass all edge-case unit tests",
                  "activityCategory": "PROGRAMMING",
                  "completionCriteria": "3 passing tests",
                  "evidenceRequirements": "Code summary + tests",
                  "requestedXpReward": 99999
                }
                """;
        MvcResult createRes = mockMvc.perform(post("/api/missions")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createMissionBody))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode mission = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("data");
        String missionId = mission.get("id").asText();
        assertThat(mission.get("xpReward").asLong()).isEqualTo(30L);

        // User B must not be able to read or complete User A's mission
        mockMvc.perform(get("/api/missions/" + missionId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/missions/" + missionId + "/activate")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        // Reject trivial/too-short completion evidence
        mockMvc.perform(post("/api/missions/" + missionId + "/complete")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evidence\":\"ok\",\"learningOutcome\":\"done\"}"))
                .andExpect(status().isBadRequest());

        // Complete with valid evidence and offline sync key
        String validComplete = """
                {
                  "evidence": "Implemented binary search in Java and verified empty, single, and duplicate bounds.",
                  "learningOutcome": "Mastered mid overflow prevention low + (high - low) / 2",
                  "durationMinutesSpent": 35,
                  "clientSyncId": "sync-uuid-001"
                }
                """;
        mockMvc.perform(post("/api/missions/" + missionId + "/complete")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validComplete))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.xpTransaction.xpAmount").value(30))
                .andExpect(jsonPath("$.data.newlyUnlockedAchievements[0].achievementCode").value("FIRST_BLOOD_QUEST"));

        // Replaying with SAME clientSyncId is idempotent and does NOT add XP again
        mockMvc.perform(post("/api/missions/" + missionId + "/complete")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validComplete))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.duplicateSynced").value(true));

        // Completing same mission with DIFFERENT clientSyncId is blocked (409 Conflict)
        String duplicateAttempt = """
                {
                  "evidence": "Trying to farm XP again for the exact same completed mission.",
                  "learningOutcome": "Attempted duplicate claim",
                  "clientSyncId": "sync-uuid-002"
                }
                """;
        mockMvc.perform(post("/api/missions/" + missionId + "/complete")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateAttempt))
                .andExpect(status().isConflict());

        // Verify total XP remained 30 and attributes were NOT auto-inflated
        mockMvc.perform(get("/api/player/stats").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalXp").value(30));

        MvcResult attrsAfter = mockMvc.perform(get("/api/player/attributes").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk()).andReturn();
        assertThat(objectMapper.readTree(attrsAfter.getResponse().getContentAsString())
                .get("data").get(0).get("status").asText()).isEqualTo("UNKNOWN");
    }

    @Test
    void refreshTokenRotationLogoutAndPasswordResetFlowWorkSecurely() throws Exception {
        JsonNode auth = registerUser("Maya", "maya@example.com", "InitialPass123!");
        String refresh = auth.get("refreshToken").asText();

        // Refresh rotates token
        MvcResult refRes = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode refData = objectMapper.readTree(refRes.getResponse().getContentAsString()).get("data");
        String nextAccess = refData.get("accessToken").asText();
        String nextRefresh = refData.get("refreshToken").asText();
        assertThat(nextRefresh).isNotEqualTo(refresh);

        // Old refresh token is now invalid
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isUnauthorized());

        // Forgot & reset password
        MvcResult forgotRes = mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"maya@example.com\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String resetToken = objectMapper.readTree(forgotRes.getResponse().getContentAsString())
                .get("data").get("resetTokenPreview").asText();

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resetToken\":\"" + resetToken + "\",\"newPassword\":\"UpdatedPass456!\"}"))
                .andExpect(status().isOk());

        // Login with new password succeeds
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"maya@example.com\",\"password\":\"UpdatedPass456!\"}"))
                .andExpect(status().isOk());

        // Logout with access token revokes active refresh
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + nextAccess))
                .andExpect(status().isOk());
    }
}
