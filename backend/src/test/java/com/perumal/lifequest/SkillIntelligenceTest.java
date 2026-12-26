package com.perumal.lifequest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.SkillBranch;
import com.perumal.lifequest.model.SkillCatalog;
import com.perumal.lifequest.model.SkillNode;
import com.perumal.lifequest.model.SkillTree;
import com.perumal.lifequest.repository.SkillCatalogRepository;
import com.perumal.lifequest.repository.SkillIntelligenceProgressRepository;
import com.perumal.lifequest.repository.SkillTreeRepository;
import com.perumal.lifequest.repository.UserAccountRepository;
import com.perumal.lifequest.repository.UserSkillRepository;
import com.perumal.lifequest.repository.XpTransactionRepository;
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
public class SkillIntelligenceTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private SkillCatalogRepository skillCatalogRepository;
    @Autowired private SkillTreeRepository skillTreeRepository;
    @Autowired private SkillIntelligenceProgressRepository progressRepository;
    @Autowired private UserSkillRepository userSkillRepository;
    @Autowired private UserAccountRepository userAccountRepository;
    @Autowired private XpTransactionRepository xpTransactionRepository;

    private String jwtToken;
    private String userId;

    @BeforeEach
    void setup() throws Exception {
        progressRepository.deleteAll();
        skillTreeRepository.deleteAll();
        userSkillRepository.deleteAll();
        userAccountRepository.deleteAll();
        xpTransactionRepository.deleteAll();

        if (skillCatalogRepository.findByCode("INTEL_BASE").isEmpty()) {
            SkillCatalog base = new SkillCatalog();
            base.setCode("INTEL_BASE");
            base.setName("Network Security Basics");
            base.setDescription("Core network defense and authentication foundations.");
            base.setTreeCategory(Enums.SkillTreeCategory.CYBERSECURITY);
            base.setTier(1);
            base.setLearningMilestones(List.of("Threat Modeling", "Input Validation"));
            base.setPracticalChallenge("Audit a sample login flow for weak validation.");
            base.setXpReward(40L);
            base.setTargetAttribute(Enums.AttributeKey.CYBERSECURITY);
            skillCatalogRepository.save(base);
        }

        if (skillCatalogRepository.findByCode("INTEL_ADV").isEmpty()) {
            SkillCatalog adv = new SkillCatalog();
            adv.setCode("INTEL_ADV");
            adv.setName("OWASP Threat Auditing");
            adv.setDescription("Advanced web vulnerability verification.");
            adv.setTreeCategory(Enums.SkillTreeCategory.CYBERSECURITY);
            adv.setTier(2);
            adv.setPrerequisites(List.of("INTEL_BASE"));
            adv.setXpReward(60L);
            adv.setTargetAttribute(Enums.AttributeKey.CYBERSECURITY);
            skillCatalogRepository.save(adv);
        }

        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"intel@lifequest.app\",\"password\":\"StrongPass123!\",\"playerName\":\"IntelTester\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        Map<?, ?> regMap = objectMapper.readValue(regRes.getResponse().getContentAsString(), Map.class);
        Map<?, ?> dataMap = (Map<?, ?>) regMap.get("data");
        jwtToken = (String) dataMap.get("accessToken");
        userId = (String) dataMap.get("userId");
    }

    @Test
    void standardSkillLifecycle_lockedPrereq_lessons_quiz_mastery_andNoDuplicateXp() throws Exception {
        // 1. Locked skill shows prerequisite & rejects startLearning
        mockMvc.perform(get("/api/skill-intelligence/standard/INTEL_ADV")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locked").value(true))
                .andExpect(jsonPath("$.masteryStage").value("LOCKED"))
                .andExpect(jsonPath("$.prerequisites[0].codeOrNodeId").value("INTEL_BASE"));

        mockMvc.perform(post("/api/skill-intelligence/standard/INTEL_ADV/start")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isBadRequest());

        // 2. Available skill: start -> complete 2 lessons -> practice -> quiz -> master
        mockMvc.perform(get("/api/skill-intelligence/standard/INTEL_BASE")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locked").value(false))
                .andExpect(jsonPath("$.masteryStage").value("AVAILABLE"))
                .andExpect(jsonPath("$.roadmap.length()").value(8));

        mockMvc.perform(post("/api/skill-intelligence/standard/INTEL_BASE/start")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.masteryStage").value("LEARNING"));

        // Lesson 1 complete (+10 XP)
        mockMvc.perform(post("/api/skill-intelligence/standard/INTEL_BASE/lessons/lesson-1/complete")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"minutesSpent\":20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.xpAwarded").value(10));

        // Duplicate lesson 1 completion awards 0 XP
        mockMvc.perform(post("/api/skill-intelligence/standard/INTEL_BASE/lessons/lesson-1/complete")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.xpAwarded").value(0));

        // Lesson 2 complete (+10 XP)
        mockMvc.perform(post("/api/skill-intelligence/standard/INTEL_BASE/lessons/lesson-2/complete")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.xpAwarded").value(10));

        // Submit practice -> PRACTICED
        mockMvc.perform(post("/api/skill-intelligence/standard/INTEL_BASE/practice")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"Audited sample auth routes and documented validation gaps.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.masteryStage").value("PRACTICED"));

        // Submit passing quiz -> PROFICIENT (+15 XP)
        mockMvc.perform(post("/api/skill-intelligence/standard/INTEL_BASE/quiz")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":{\"q1\":1,\"q2\":1,\"q3\":1,\"q4\":1}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.masteryStage").value("PROFICIENT"))
                .andExpect(jsonPath("$.quizResult.passed").value(true))
                .andExpect(jsonPath("$.quizResult.score").value(100));

        // Master skill -> MASTERED (+40 XP)
        mockMvc.perform(post("/api/skill-intelligence/standard/INTEL_BASE/master")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evidence\":\"Completed full threat model and fixed input validation in test app.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.masteryStage").value("MASTERED"))
                .andExpect(jsonPath("$.masteryPercent").value(100))
                .andExpect(jsonPath("$.xpAwarded").value(40));

        // INTEL_ADV is now unlocked because INTEL_BASE is mastered!
        mockMvc.perform(get("/api/skill-intelligence/standard/INTEL_ADV")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locked").value(false));

        long txCount = xpTransactionRepository.findAll().stream()
                .filter(tx -> userId.equals(tx.getUserId()))
                .count();
        assertThat(txCount).isEqualTo(4); // lesson-1, lesson-2, quiz, master
    }

    @Test
    void customTreeNodeIntelligence_returnsDomainSyllabusAndPersistsProgress() throws Exception {
        SkillNode node = new SkillNode();
        node.setNodeId("node-sec-1");
        node.setSkillName("SQL Injection Defense");
        node.setDescription("Prevent injection via parameterized queries.");
        node.setDifficulty("BEGINNER");
        node.setEstimatedDuration("2 hours");
        node.setSubskills(List.of("Prepared Statements", "Input Allowlists"));
        node.setPracticalTask("Refactor dynamic SQL query into prepared statement.");
        node.setXpReward(35L);

        SkillBranch branch = new SkillBranch();
        branch.setBranchId("br-1");
        branch.setName("AppSec Core");
        branch.setNodes(List.of(node));

        SkillTree tree = new SkillTree();
        tree.setUserId(userId);
        tree.setName("Cybersecurity");
        tree.setBranches(List.of(branch));
        tree.setCreatedAt(Instant.now());
        tree.setUpdatedAt(Instant.now());
        tree = skillTreeRepository.save(tree);

        mockMvc.perform(get("/api/skill-intelligence/custom/" + tree.getId() + "/node-sec-1")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceType").value("CUSTOM"))
                .andExpect(jsonPath("$.skillName").value("SQL Injection Defense"))
                .andExpect(jsonPath("$.modules.length()").value(3))
                .andExpect(jsonPath("$.roadmap.length()").value(8));
    }
}
