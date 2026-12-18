package com.perumal.lifequest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RpgExtendedControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private MongoTemplate mongoTemplate;

    private String token;

    @BeforeEach
    void setup() throws Exception {
        for (String name : mongoTemplate.getCollectionNames()) {
            mongoTemplate.dropCollection(name);
        }
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerName\":\"Vikram\",\"email\":\"vikram@example.com\",\"password\":\"StrongPass123!\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode data = objectMapper.readTree(res.getResponse().getContentAsString()).get("data");
        token = data.get("accessToken").asText();
    }

    @Test
    void resourcesPhysicalAcademicAndGovEndpointsPersistCleanly() throws Exception {
        // Resources start unassessed (null) and update transparently
        mockMvc.perform(put("/api/rpg-status/resources")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sleepQuality\":80,\"perceivedEnergy\":75,\"stressLevel\":25,\"physicalFatigue\":20,\"recoveryFeeling\":85,\"studyFocus\":82}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hp").value(82))
                .andExpect(jsonPath("$.data.mp").value(79));

        // Physical measurements & exercise log
        mockMvc.perform(put("/api/rpg-status/physical/measurements")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"heightCm\":172,\"weightKg\":66,\"trainingLevel\":\"BEGINNER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trainingLevel").value("BEGINNER"));

        mockMvc.perform(post("/api/rpg-status/physical/exercises")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exerciseName\":\"Push-ups\",\"category\":\"STRENGTH\",\"sets\":3,\"reps\":15}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.exerciseLogs[0].exerciseName").value("Push-ups"));

        // Anna University Academic Record
        mockMvc.perform(put("/api/rpg-status/academic")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"university\":\"Anna University\",\"degree\":\"B.E.\",\"department\":\"CSE\",\"currentSemester\":\"6\",\"cgpa\":8.4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.university").value("Anna University"))
                .andExpect(jsonPath("$.data.cgpa").value(8.4));

        // Government Exam & TN Job Tracker
        mockMvc.perform(post("/api/rpg-status/gov-exams")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examName\":\"TNPSC Group II\",\"targetYear\":\"2026\",\"totalTopics\":100,\"topicsCompleted\":40,\"correctAnswers\":45,\"incorrectAnswers\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.syllabusPercent").value(40.0))
                .andExpect(jsonPath("$.data.accuracyPercent").value(90.0));

        mockMvc.perform(post("/api/rpg-status/gov-jobs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recruitmentName\":\"TNPSC Combined Civil Services II\",\"region\":\"TAMIL_NADU\",\"board\":\"TNPSC\",\"verifiedOfficial\":false}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.region").value("TAMIL_NADU"));
    }
}
