package com.perumal.lifequest;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.model.BossRaid;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.repository.BossRaidRepository;
import com.perumal.lifequest.repository.PlayerProfileRepository;
import com.perumal.lifequest.repository.UserAccountRepository;
import com.perumal.lifequest.repository.XpTransactionRepository;
import com.perumal.lifequest.service.BossRaidService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class BossRaidServiceTest {

    @Autowired private BossRaidService bossRaidService;
    @Autowired private BossRaidRepository bossRaidRepository;
    @Autowired private UserAccountRepository userRepository;
    @Autowired private PlayerProfileRepository profileRepository;
    @Autowired private XpTransactionRepository xpRepository;

    private String createUserWithLevel(int level) {
        String email = "boss_test_" + UUID.randomUUID() + "@example.com";
        UserAccount u = new UserAccount();
        u.setEmail(email);
        u.setPasswordHash("$2a$10$dummyhashdummyhashdummyhashdummyhashdummyhashdummyhashdu");
        u.setCreatedAt(Instant.now());
        u.setUpdatedAt(Instant.now());
        u = userRepository.save(u);

        PlayerProfile p = new PlayerProfile();
        p.setUserId(u.getId());
        p.setPlayerName("Raid Tester");
        p.setLevel(level);
        p.setTotalXp((level - 1) * 500L);
        p.setXpForNextLevel(500L);
        p.setCreatedAt(Instant.now());
        p.setUpdatedAt(Instant.now());
        profileRepository.save(p);
        return u.getId();
    }

    private void cleanupUser(String userId) {
        bossRaidRepository.findByUserIdAndStatusOrderByUpdatedAtDesc(userId, "AVAILABLE").forEach(bossRaidRepository::delete);
        bossRaidRepository.findByUserIdAndStatusOrderByUpdatedAtDesc(userId, "ACTIVE").forEach(bossRaidRepository::delete);
        bossRaidRepository.findByUserIdAndStatusOrderByUpdatedAtDesc(userId, "DEFEATED").forEach(bossRaidRepository::delete);
        xpRepository.findByUserIdOrderByCompletionTimestampDesc(userId).forEach(xpRepository::delete);
        profileRepository.findByUserId(userId).ifPresent(profileRepository::delete);
        userRepository.deleteById(userId);
    }

    @Test
    @SuppressWarnings("unchecked")
    void fullBossRaidLifecycleEnforcesScalingSecurityAndDuplicatePrevention() {
        String userA = createUserWithLevel(1);
        String userB = createUserWithLevel(5);
        try {
            Map<String, Object> dashA = bossRaidService.getDashboard(userA, "ALL");
            List<BossRaid> dailyA = (List<BossRaid>) dashA.get("dailyRaids");
            List<BossRaid> weeklyA = (List<BossRaid>) dashA.get("weeklyRaids");
            assertEquals(5, dailyA.size(), "All 5 boss categories must exist for daily raids");
            assertEquals(5, weeklyA.size(), "All 5 boss categories must exist for weekly raids");

            // Viewing dashboard awards 0 XP
            assertEquals(0L, profileRepository.findByUserId(userA).orElseThrow().getTotalXp());

            // Level scaling: Level 5 user gets higher boss HP & XP than Level 1
            Map<String, Object> dashB = bossRaidService.getDashboard(userB, "DAILY");
            List<BossRaid> dailyB = (List<BossRaid>) dashB.get("dailyRaids");
            BossRaid bossA = dailyA.get(0);
            BossRaid bossB = dailyB.stream().filter(b -> b.getTemplateCode().equals(bossA.getTemplateCode())).findFirst().orElseThrow();
            assertTrue(bossB.getMaxHp() > bossA.getMaxHp(), "Higher level player must face higher boss HP");
            assertTrue(bossB.getRewardXp() > bossA.getRewardXp(), "Higher level player must earn scaled server XP");

            // Cross-user isolation: userB cannot accept or modify userA's raid
            assertThrows(BusinessException.class, () -> bossRaidService.acceptRaid(userB, bossA.getId()));

            // Cannot hit objective before accepting
            String firstObjKey = bossA.getObjectives().get(0).getKey();
            assertThrows(BusinessException.class,
                    () -> bossRaidService.completeObjective(userA, bossA.getId(), firstObjKey, "Completed real study session"));

            // Accepting awards 0 XP
            BossRaid accepted = bossRaidService.acceptRaid(userA, bossA.getId());
            assertEquals("ACTIVE", accepted.getStatus());
            assertEquals(0L, profileRepository.findByUserId(userA).orElseThrow().getTotalXp());

            // Complete each objective with valid evidence; HP reduces strictly by server objective damage
            int expectedHp = accepted.getMaxHp();
            for (int i = 0; i < accepted.getObjectives().size(); i++) {
                BossRaid.Objective obj = accepted.getObjectives().get(i);
                Map<String, Object> hit = bossRaidService.completeObjective(
                        userA, accepted.getId(), obj.getKey(), "Verified completion proof for " + obj.getTitle());
                expectedHp = Math.max(0, expectedHp - obj.getDamage());
                assertEquals(expectedHp, hit.get("remainingHp"));

                if (i < accepted.getObjectives().size() - 1) {
                    assertEquals(false, hit.get("bossDefeated"));
                    assertEquals(0L, hit.get("xpAwarded"));
                    // Duplicate objective completion blocked
                    assertThrows(BusinessException.class,
                            () -> bossRaidService.completeObjective(userA, accepted.getId(), obj.getKey(), "Duplicate attempt proof"));
                } else {
                    assertEquals(true, hit.get("bossDefeated"));
                    assertEquals(accepted.getRewardXp(), hit.get("xpAwarded"));
                }
            }

            // Verify centralized XP ledger recorded exactly 1 transaction and updated player profile
            long xpAfterDefeat = profileRepository.findByUserId(userA).orElseThrow().getTotalXp();
            assertEquals(accepted.getRewardXp(), xpAfterDefeat);
            assertEquals(1, xpRepository.findByUserIdOrderByCompletionTimestampDesc(userA).size());

            // Re-completing defeated boss must fail
            assertThrows(BusinessException.class,
                    () -> bossRaidService.completeObjective(userA, accepted.getId(), firstObjKey, "Retry defeated boss"));

            // Paginated raid history contains the defeated boss only for userA
            Page<BossRaid> histA = bossRaidService.getHistory(userA, 0, 10);
            assertEquals(1, histA.getTotalElements());
            assertEquals("DEFEATED", histA.getContent().get(0).getStatus());
            assertEquals(0, bossRaidService.getHistory(userB, 0, 10).getTotalElements());
        } finally {
            cleanupUser(userA);
            cleanupUser(userB);
        }
    }
}
