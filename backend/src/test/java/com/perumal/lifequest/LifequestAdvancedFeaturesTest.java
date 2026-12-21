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

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LifequestAdvancedFeaturesTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private MongoTemplate mongoTemplate;
    @Autowired private SeedDataInitializer seedDataInitializer;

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
                        .content("{\"playerName\":\"Rohan\",\"email\":\"rohan@example.com\",\"password\":\"StrongPass123!\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        token = objectMapper.readTree(res.getResponse().getContentAsString()).get("data").get("accessToken").asText();
    }

    @Test
    void skillTreeEnforcesPrerequisitesAndPracticalAssessmentBeforeUnlock() throws Exception {
        // Tier 2 CS_DSA must fail when prerequisites (CS_FUNDAMENTALS, PROG_PROBLEM_SOLVING) are locked
        String unlockBody = """
                {
                  "challengeSubmission": "Implemented BFS and HashMap in Java with full unit test coverage.",
                  "assessmentAnswer": "Hash table lookup is O(1) average while balanced BST lookup is O(log n) worst case.",
                  "completionEvidence": "GitHub commit and passing JUnit run"
                }
                """;
        mockMvc.perform(post("/api/skills/CS_DSA/unlock")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unlockBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Prerequisites")));

        // Tier 1 CS_FUNDAMENTALS (no prerequisites) unlocks with evidence and awards XP once
        mockMvc.perform(post("/api/skills/CS_FUNDAMENTALS/unlock")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unlockBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userSkill.status").value("UNLOCKED"))
                .andExpect(jsonPath("$.data.xpTransaction.xpAmount").value(25));
    }

    @Test
    void fitnessRequiresReadinessProfileFirstAndIncludesMedicalSafetyGuidance() throws Exception {
        // Generating before readiness fails
        mockMvc.perform(post("/api/workouts/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"focusCategory\":\"STRENGTH\"}"))
                .andExpect(status().isBadRequest());

        String readinessBody = """
                {
                  "fitnessExperience": "BEGINNER",
                  "currentAbility": "Can walk 20 minutes and do 5 incline pushups",
                  "availableEquipment": ["Bodyweight", "Mat"],
                  "availableTrainingDaysPerWeek": 3,
                  "trainingDurationMinutes": 30,
                  "fitnessGoals": ["Build foundational strength", "Improve stamina"],
                  "physicalLimitations": "Mild left knee sensitivity"
                }
                """;
        mockMvc.perform(put("/api/workouts/readiness")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(readinessBody))
                .andExpect(status().isOk());

        MvcResult genRes = mockMvc.perform(post("/api/workouts/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"focusCategory\":\"STRENGTH\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.safetyNotice", containsString("chest pain")))
                .andExpect(jsonPath("$.data.difficulty").value("BEGINNER"))
                .andReturn();

        String workoutId = objectMapper.readTree(genRes.getResponse().getContentAsString()).get("data").get("id").asText();
        mockMvc.perform(post("/api/workouts/" + workoutId + "/complete")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completionEvidence\":\"Completed warmup, 2x8 incline pushups, and cooldown calmly.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.xpTransaction.xpAmount").value(25));
    }

    @Test
    void trainingSectorCanBeChangedBeforeStartingAndImpossibleTierIsLocked() throws Exception {
        mockMvc.perform(put("/api/training/today/selection")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sector\":\"CORE\",\"difficultyTier\":\"INTERMEDIATE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.focusType").value("CORE"))
                .andExpect(jsonPath("$.data.difficultyTier").value("INTERMEDIATE"))
                .andExpect(jsonPath("$.data.selectedSector").value("CORE"))
                .andExpect(jsonPath("$.data.exercises[0].sets").value(3))
                .andExpect(jsonPath("$.data.exercises[0].targetMinReps").value(25))
                .andExpect(jsonPath("$.data.xpReward").value(20));

        mockMvc.perform(put("/api/training/today/selection")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sector\":\"PUSH\",\"difficultyTier\":\"IMPOSSIBLE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("12 completed training sessions")));

        mockMvc.perform(put("/api/training/today/selection")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sector\":\"REST\",\"difficultyTier\":\"IMPOSSIBLE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("12 completed training sessions")));
    }

    @Test
    void restSelectionHasNoExercisesXpOrCompletionReward() throws Exception {
        MvcResult selected = mockMvc.perform(put("/api/training/today/selection")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sector\":\"REST\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.focusType").value("REST"))
                .andExpect(jsonPath("$.data.xpReward").value(0))
                .andExpect(jsonPath("$.data.exercises").isEmpty())
                .andReturn();

        String sessionId = objectMapper.readTree(selected.getResponse().getContentAsString())
                .get("data").get("id").asText();
        mockMvc.perform(post("/api/training/sessions/" + sessionId + "/warmup")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalXpEarned").value(0));
        mockMvc.perform(post("/api/training/sessions/" + sessionId + "/warmup")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalXpEarned").value(0));
        mockMvc.perform(post("/api/training/sessions/" + sessionId + "/complete")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"perceivedEffort\":1,\"notes\":\"Rest day\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("never award XP")));
    }

    @Test
    void pausedWorkoutCannotLogSetsUntilResumed() throws Exception {
        MvcResult selected = mockMvc.perform(put("/api/training/today/selection")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sector\":\"CORE\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String sessionId = objectMapper.readTree(selected.getResponse().getContentAsString())
                .get("data").get("id").asText();

        mockMvc.perform(post("/api/training/sessions/" + sessionId + "/warmup")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/training/sessions/" + sessionId + "/pause")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PAUSED"));
        mockMvc.perform(post("/api/training/sessions/" + sessionId + "/exercises/CORE_S1/set")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":20}"))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/training/sessions/" + sessionId + "/resume")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));
        mockMvc.perform(post("/api/training/sessions/" + sessionId + "/exercises/CORE_S1/set")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.session.status").value("IN_PROGRESS"));
        mockMvc.perform(post("/api/training/sessions/" + sessionId + "/complete")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"perceivedEffort\":5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Complete all prescribed sets")));
    }

    @Test
    void dailyTrackingReportsAndAiFallbackCommandsAndPrivacyExportWork() throws Exception {
        // START DAY -> UPDATE -> END DAY -> WEEKLY -> MONTHLY
        mockMvc.perform(post("/api/reports/day/start").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.todaysMissions").isArray());

        mockMvc.perform(post("/api/reports/day/end")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productivityRating\":6,\"summaryNotes\":\"Focused morning block\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productivityRating").value(6));

        mockMvc.perform(get("/api/reports/weekly").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.xpEarned").value(0));

        mockMvc.perform(get("/api/reports/monthly").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // AI Chat Command: BOSS BATTLE & Rule-Based Fallback Programming Hints
        MvcResult cmdRes = mockMvc.perform(post("/api/ai/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"BOSS BATTLE\",\"learningMode\":\"GENERAL_GM\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assistantMessage.commandExecuted").value("BOSS BATTLE"))
                .andReturn();
        String convId = objectMapper.readTree(cmdRes.getResponse().getContentAsString())
                .get("data").get("conversation").get("id").asText();

        mockMvc.perform(post("/api/ai/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"conversationId\":\"" + convId + "\",\"message\":\"Teach me sliding window\",\"learningMode\":\"PROGRAMMING\",\"hintsOnly\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assistantMessage.providerUsed").value("rule-based-fallback"))
                .andExpect(jsonPath("$.data.assistantMessage.content", containsString("Hints-First")));

        // Attribute assessment + Privacy export (excludes passwordHash)
        mockMvc.perform(post("/api/player/attributes/PROGRAMMING_SKILLS/assess")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":68,\"assessmentMethod\":\"PRACTICAL_CHALLENGE\",\"evidence\":\"Solved 12 DSA problems with unit tests\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentScore").value(68));

        MvcResult exportRes = mockMvc.perform(get("/api/privacy/export").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode exportData = objectMapper.readTree(exportRes.getResponse().getContentAsString()).get("data");
        assert exportData.get("account").get("passwordHash") == null;
        assert exportData.get("attributes").size() == com.perumal.lifequest.model.Enums.AttributeKey.values().length;
    }
}
