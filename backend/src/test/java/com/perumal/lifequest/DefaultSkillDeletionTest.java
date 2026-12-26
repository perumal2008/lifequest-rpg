package com.perumal.lifequest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.SkillCatalog;
import com.perumal.lifequest.repository.SkillCatalogRepository;
import com.perumal.lifequest.repository.UserAccountRepository;
import com.perumal.lifequest.repository.UserSkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class DefaultSkillDeletionTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private SkillCatalogRepository skillCatalogRepository;
    @Autowired private UserSkillRepository userSkillRepository;
    @Autowired private UserAccountRepository userAccountRepository;

    private String jwtToken;

    @BeforeEach
    void setup() throws Exception {
        userSkillRepository.deleteAll();
        userAccountRepository.deleteAll();

        if (skillCatalogRepository.findByCode("DEF_TEST_1").isEmpty()) {
            SkillCatalog s1 = new SkillCatalog();
            s1.setCode("DEF_TEST_1");
            s1.setName("Default Knowledge Node");
            s1.setDescription("Preloaded baseline node");
            s1.setTreeCategory(Enums.SkillTreeCategory.KNOWLEDGE);
            s1.setTier(1);
            s1.setXpReward(20L);
            s1.setTargetAttribute(Enums.AttributeKey.GENERAL_KNOWLEDGE);
            skillCatalogRepository.save(s1);
        }

        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"skilldel@lifequest.app\",\"password\":\"StrongPass123!\",\"playerName\":\"SkillDelTester\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Map<?, ?> body = objectMapper.readValue(regRes.getResponse().getContentAsString(), Map.class);
        Map<?, ?> data = (Map<?, ?>) body.get("data");
        this.jwtToken = (String) data.get("accessToken");
    }

    @Test
    void deletingDefaultSkillRemovesItForUserOnlyAndPersistsAcrossRequests() throws Exception {
        // Delete default skill for this user
        mockMvc.perform(delete("/api/skills/DEF_TEST_1")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deleted").value(true))
                .andExpect(jsonPath("$.data.code").value("DEF_TEST_1"));

        // Verify it no longer appears in GET /api/skills for this user
        MvcResult listRes = mockMvc.perform(get("/api/skills")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andReturn();
        Map<?, ?> listBody = objectMapper.readValue(listRes.getResponse().getContentAsString(), Map.class);
        List<?> skills = (List<?>) listBody.get("data");
        boolean stillPresent = skills.stream()
                .map(o -> (Map<?, ?>) o)
                .anyMatch(m -> "DEF_TEST_1".equals(m.get("code")));
        assertThat(stillPresent).isFalse();

        // Global catalog record remains intact for other users
        assertThat(skillCatalogRepository.findByCode("DEF_TEST_1")).isPresent();
    }

    @Test
    void deletingEntireDefaultTreeRemovesCategoryForUserOnlyAndPreservesCatalog() throws Exception {
        mockMvc.perform(delete("/api/skills/trees/KNOWLEDGE")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deleted").value(true))
                .andExpect(jsonPath("$.data.treeCategory").value("KNOWLEDGE"));

        // Verify KNOWLEDGE tree no longer appears in /api/skills/progress for this user
        MvcResult progRes = mockMvc.perform(get("/api/skills/progress")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andReturn();
        Map<?, ?> progBody = objectMapper.readValue(progRes.getResponse().getContentAsString(), Map.class);
        Map<?, ?> progData = (Map<?, ?>) progBody.get("data");
        List<?> trees = (List<?>) progData.get("trees");
        boolean knowledgeStillPresent = trees.stream()
                .map(o -> (Map<?, ?>) o)
                .anyMatch(m -> "KNOWLEDGE".equals(m.get("treeCategory")));
        assertThat(knowledgeStillPresent).isFalse();

        // Global catalog remains intact
        assertThat(skillCatalogRepository.findByCode("DEF_TEST_1")).isPresent();
    }
}
