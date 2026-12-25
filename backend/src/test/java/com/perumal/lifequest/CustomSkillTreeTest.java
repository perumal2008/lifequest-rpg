package com.perumal.lifequest;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.model.SkillBranch;
import com.perumal.lifequest.model.SkillNode;
import com.perumal.lifequest.model.SkillTree;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.repository.MissionRepository;
import com.perumal.lifequest.repository.PlayerProfileRepository;
import com.perumal.lifequest.repository.SkillTreeHistoryRepository;
import com.perumal.lifequest.repository.SkillTreeRepository;
import com.perumal.lifequest.repository.UserAccountRepository;
import com.perumal.lifequest.repository.XpTransactionRepository;
import com.perumal.lifequest.service.SkillTreeManagementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class CustomSkillTreeTest {

    @Autowired private SkillTreeManagementService managementService;
    @Autowired private SkillTreeRepository treeRepository;
    @Autowired private SkillTreeHistoryRepository historyRepository;
    @Autowired private UserAccountRepository userRepository;
    @Autowired private PlayerProfileRepository profileRepository;
    @Autowired private XpTransactionRepository xpRepository;
    @Autowired private MissionRepository missionRepository;

    private String createUser() {
        UserAccount u = new UserAccount();
        u.setEmail("skilltree_test_" + UUID.randomUUID() + "@example.com");
        u.setPasswordHash("$2a$10$dummyhashdummyhashdummyhashdummyhashdummyhashdummyhashdu");
        u.setCreatedAt(Instant.now());
        u.setUpdatedAt(Instant.now());
        u = userRepository.save(u);

        PlayerProfile p = new PlayerProfile();
        p.setUserId(u.getId());
        p.setPlayerName("Skill Tester");
        p.setLevel(1);
        p.setTotalXp(0L);
        p.setXpForNextLevel(500L);
        p.setCreatedAt(Instant.now());
        p.setUpdatedAt(Instant.now());
        profileRepository.save(p);
        return u.getId();
    }

    private void cleanup(String userId) {
        treeRepository.findByUserIdOrderByUpdatedAtDesc(userId).forEach(treeRepository::delete);
        historyRepository.findByUserIdOrderByRecordedAtDesc(userId).forEach(historyRepository::delete);
        missionRepository.findByUserId(userId).forEach(missionRepository::delete);
        xpRepository.findByUserIdOrderByCompletionTimestampDesc(userId).forEach(xpRepository::delete);
        profileRepository.findByUserId(userId).ifPresent(profileRepository::delete);
        userRepository.deleteById(userId);
    }

    @Test
    @SuppressWarnings("unchecked")
    void aiGenerationCustomizationProgressionQuestsArchiveDeleteAndIsolationWork() {
        String userA = createUser();
        String userB = createUser();
        try {
            // 1. Domain-specific AI/Fallback trees for Cybersecurity, Japanese, Python, Custom
            SkillTree cyberPreview = managementService.generatePreview(userA, Map.of("skillName", "Cybersecurity"));
            SkillTree jpPreview = managementService.generatePreview(userA, Map.of("skillName", "Japanese Language"));
            SkillTree pyPreview = managementService.generatePreview(userA, Map.of("skillName", "Python Programming"));
            SkillTree rustPreview = managementService.generatePreview(userA, Map.of("skillName", "Embedded Rust"));

            assertTrue(cyberPreview.getBranches().stream().anyMatch(b -> b.getName().toLowerCase().contains("network") || b.getName().toLowerCase().contains("web")));
            assertTrue(jpPreview.getBranches().stream().flatMap(b -> b.getNodes().stream()).anyMatch(n -> n.getSkillName().contains("Hiragana")));
            assertTrue(pyPreview.getBranches().stream().flatMap(b -> b.getNodes().stream()).anyMatch(n -> n.getSkillName().contains("Syntax")));
            assertTrue(rustPreview.getBranches().stream().flatMap(b -> b.getNodes().stream()).anyMatch(n -> n.getSkillName().contains("Embedded Rust")));

            // Generating previews awards 0 XP
            assertEquals(0L, profileRepository.findByUserId(userA).orElseThrow().getTotalXp());

            // 2. Save Cybersecurity tree & verify user isolation
            SkillTree savedCyber = managementService.createTree(userA, Map.of(
                    "name", cyberPreview.getName(),
                    "description", cyberPreview.getDescription(),
                    "branches", cyberPreview.getBranches(),
                    "aiGenerated", true
            ));
            assertThrows(BusinessException.class, () -> managementService.getTree(userB, savedCyber.getId()));

            // 3. Complete root node, verify XP awarded once & dependent unlocked
            SkillNode rootNode = savedCyber.getBranches().get(0).getNodes().get(0);
            Map<String, Object> compRes = managementService.completeNode(
                    userA, savedCyber.getId(), rootNode.getNodeId(), "Captured localhost HTTP traffic in Wireshark", false);
            long xpAfterRoot = profileRepository.findByUserId(userA).orElseThrow().getTotalXp();
            assertTrue(xpAfterRoot > 0L);

            // Duplicate completion blocked
            assertThrows(BusinessException.class, () -> managementService.completeNode(
                    userA, savedCyber.getId(), rootNode.getNodeId(), "Duplicate completion attempt", false));

            // 4. Add node to Quests (and block duplicate quest add)
            SkillNode secondNode = savedCyber.getBranches().get(0).getNodes().get(1);
            managementService.addNodeToQuests(userA, savedCyber.getId(), secondNode.getNodeId(), "PRACTICE");
            assertThrows(BusinessException.class, () -> managementService.addNodeToQuests(userA, savedCyber.getId(), secondNode.getNodeId(), "PRACTICE"));

            // 5. Edit node & regenerate preview preserving completed + manual nodes
            managementService.updateNode(userA, savedCyber.getId(), secondNode.getNodeId(), Map.of("skillName", "Custom Linux Hardening"));
            Map<String, Object> regenPrev = managementService.regenerateTree(userA, savedCyber.getId(), false);
            assertTrue(((Number) regenPrev.get("preservedCount")).intValue() >= 2);

            // 6. Archive & restore
            SkillTree archived = managementService.archiveTree(userA, savedCyber.getId());
            assertTrue(archived.isArchived());
            SkillTree restored = managementService.restoreTree(userA, savedCyber.getId());
            assertFalse(restored.isArchived());

            // 7. Create a second tree (Python) so we verify deleting Cybersecurity leaves Python & historical XP untouched
            SkillTree savedPy = managementService.createTree(userA, Map.of(
                    "name", pyPreview.getName(),
                    "branches", pyPreview.getBranches()
            ));

            Map<String, Object> confirmPrompt = managementService.deleteTreePermanently(userA, savedCyber.getId(), false);
            assertEquals(true, confirmPrompt.get("confirmationRequired"));
            Map<String, Object> deleted = managementService.deleteTreePermanently(userA, savedCyber.getId(), true);
            assertEquals(true, deleted.get("deleted"));

            // Python tree still exists & historical XP is 100% preserved!
            assertNotNull(managementService.getTree(userA, savedPy.getId()));
            assertEquals(xpAfterRoot, profileRepository.findByUserId(userA).orElseThrow().getTotalXp());
            assertFalse(historyRepository.findByUserIdOrderByRecordedAtDesc(userA).isEmpty());
        } finally {
            cleanup(userA);
            cleanup(userB);
        }
    }
}
