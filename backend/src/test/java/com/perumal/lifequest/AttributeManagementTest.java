package com.perumal.lifequest;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.CharacterAttribute;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.Mission;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.repository.CharacterAttributeRepository;
import com.perumal.lifequest.repository.MissionRepository;
import com.perumal.lifequest.repository.PlayerProfileRepository;
import com.perumal.lifequest.repository.UserAccountRepository;
import com.perumal.lifequest.service.AttributeService;
import com.perumal.lifequest.service.MissionEngineService;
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
public class AttributeManagementTest {

    @Autowired
    private AttributeService attributeService;

    @Autowired
    private CharacterAttributeRepository attributeRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private MissionRepository missionRepository;

    @Autowired
    private PlayerProfileRepository playerProfileRepository;

    @Autowired
    private MissionEngineService missionEngineService;

    private String createTestUser(String suffix) {
        UserAccount u = new UserAccount();
        u.setEmail("attr-test-" + suffix + "-" + UUID.randomUUID() + "@example.com");
        u.setPasswordHash("hashed");
        u.setOnboardingCompleted(true);
        String userId = userAccountRepository.save(u).getId();

        PlayerProfile profile = new PlayerProfile();
        profile.setUserId(userId);
        profile.setPlayerName("Tester " + suffix);
        playerProfileRepository.save(profile);
        return userId;
    }

    @Test
    void deleteAndRestorePreservesIdentityScoreAndBlocksArbitraryOrDuplicateRestore() {
        String userId = createTestUser("u1");
        String otherUserId = createTestUser("u2");

        List<CharacterAttribute> active = attributeService.getAllForUser(userId);
        assertFalse(active.isEmpty());
        int initialCount = active.size();

        // Assess CYBERSECURITY before deletion so we verify history preservation
        CharacterAttribute assessed = attributeService.assessAttribute(
                userId,
                Enums.AttributeKey.CYBERSECURITY,
                new RpgDtos.AttributeAssessmentRequest(72, "PRACTICAL_CHALLENGE", "Completed OWASP Top 10 audit lab", "Baseline", null)
        );
        assertEquals(72, assessed.getCurrentScore());
        String originalId = assessed.getId();

        // Delete CYBERSECURITY
        attributeService.deleteAttribute(userId, Enums.AttributeKey.CYBERSECURITY);

        List<CharacterAttribute> afterDeleteActive = attributeService.getAllForUser(userId);
        assertEquals(initialCount - 1, afterDeleteActive.size());
        assertTrue(afterDeleteActive.stream().noneMatch(a -> a.getAttributeKey() == Enums.AttributeKey.CYBERSECURITY));

        List<CharacterAttribute> deletedList = attributeService.getDeletedForUser(userId);
        assertEquals(1, deletedList.size());
        assertEquals(Enums.AttributeKey.CYBERSECURITY, deletedList.get(0).getAttributeKey());
        assertEquals(72, deletedList.get(0).getCurrentScore());

        // Ownership check: otherUser has 0 deleted attributes and cannot restore userId's deleted attribute
        assertTrue(attributeService.getDeletedForUser(otherUserId).isEmpty());
        assertThrows(BusinessException.class, () -> attributeService.restoreAttribute(otherUserId, "CYBERSECURITY"));

        // Arbitrary attribute creation blocked
        assertThrows(BusinessException.class, () -> attributeService.restoreAttribute(userId, "MADE_UP_MAGIC_STAT"));

        // Restore CYBERSECURITY
        CharacterAttribute restored = attributeService.restoreAttribute(userId, "CYBERSECURITY");
        assertEquals(originalId, restored.getId());
        assertEquals(72, restored.getCurrentScore());
        assertFalse(restored.isDeleted());
        assertTrue(attributeService.getDeletedForUser(userId).isEmpty());
        assertEquals(initialCount, attributeService.getAllForUser(userId).size());

        // Duplicate restoration blocked
        assertThrows(BusinessException.class, () -> attributeService.restoreAttribute(userId, "CYBERSECURITY"));
    }

    @Test
    void attributeDetailAndMissionCompletionProgressionAreBackendAuthoritative() {
        String userId = createTestUser("prog");
        attributeService.getAllForUser(userId);

        Mission mission = new Mission();
        mission.setUserId(userId);
        mission.setTitle("Analyze Indian Polity Fundamental Rights");
        mission.setCategory(Enums.MissionCategory.DAILY);
        mission.setDifficulty(Enums.MissionDifficulty.MEDIUM);
        mission.setObjective("Complete Article 14-32 summary");
        mission.setXpReward(40L);
        mission.setActivityCategory(Enums.ActivityCategory.STUDY);
        mission.setTargetAttribute(Enums.AttributeKey.GENERAL_STUDIES);
        mission.setSkillTreeCategory(Enums.SkillTreeCategory.TAMIL_NADU);
        mission.setStatus(Enums.MissionStatus.ACTIVE);
        mission.setCreatedAt(Instant.now());
        mission.setUpdatedAt(Instant.now());
        Mission savedMission = missionRepository.save(mission);

        // Detail before completion shows connected trees & pending mission in recommendedNextActions
        Map<String, Object> detailBefore = attributeService.getAttributeDetail(userId, Enums.AttributeKey.GENERAL_STUDIES);
        assertNotNull(detailBefore.get("overview"));
        assertNotNull(detailBefore.get("howScoreWorks"));
        assertNotNull(detailBefore.get("connectedSkillTrees"));
        assertNotNull(detailBefore.get("progressionPipeline"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> actionsBefore = (List<Map<String, Object>>) detailBefore.get("recommendedNextActions");
        assertTrue(actionsBefore.stream().anyMatch(a -> String.valueOf(a.get("title")).contains("Analyze Indian Polity Fundamental Rights")));

        // Complete mission -> updates GENERAL_STUDIES score & attributeXp
        missionEngineService.completeMission(
                userId,
                savedMission.getId(),
                new RpgDtos.CompleteMissionRequest("Completed notes for Articles 14-32", "Mastered writs", 35, null)
        );

        CharacterAttribute updatedAttr = attributeRepository.findByUserIdAndAttributeKey(userId, Enums.AttributeKey.GENERAL_STUDIES).orElseThrow();
        assertNotNull(updatedAttr.getCurrentScore());
        assertTrue(updatedAttr.getAttributeXp() >= 40L);

        // Duplicate mission completion blocked
        assertThrows(BusinessException.class, () -> missionEngineService.completeMission(
                userId,
                savedMission.getId(),
                new RpgDtos.CompleteMissionRequest("Duplicate try", "Duplicate", 10, null)
        ));
    }
}
