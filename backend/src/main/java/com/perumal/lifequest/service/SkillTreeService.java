package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.SkillCatalog;
import com.perumal.lifequest.model.UserSkill;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.repository.SkillCatalogRepository;
import com.perumal.lifequest.repository.UserSkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SkillTreeService {

    private final SkillCatalogRepository skillCatalogRepository;
    private final UserSkillRepository userSkillRepository;
    private final XpLedgerService xpLedgerService;
    private final AchievementService achievementService;
    private final AuditLogService auditLogService;

    public SkillTreeService(SkillCatalogRepository skillCatalogRepository,
                            UserSkillRepository userSkillRepository,
                            XpLedgerService xpLedgerService,
                            AchievementService achievementService,
                            AuditLogService auditLogService) {
        this.skillCatalogRepository = skillCatalogRepository;
        this.userSkillRepository = userSkillRepository;
        this.xpLedgerService = xpLedgerService;
        this.achievementService = achievementService;
        this.auditLogService = auditLogService;
    }

    private static final long CATALOG_TTL_MS = 300_000L;
    private volatile List<SkillCatalog> cachedCatalog = List.of();
    private volatile long catalogCachedAt = 0L;

    private List<SkillCatalog> getCatalog() {
        long now = System.currentTimeMillis();
        List<SkillCatalog> snap = cachedCatalog;
        if (snap.isEmpty() || (now - catalogCachedAt) > CATALOG_TTL_MS) {
            snap = skillCatalogRepository.findAllByOrderByTreeCategoryAscTierAsc();
            cachedCatalog = snap;
            catalogCachedAt = now;
        }
        return snap;
    }

    public List<Map<String, Object>> getAllSkillsForUser(String userId) {
        List<SkillCatalog> catalog = getCatalog();
        Map<String, UserSkill> userMap = userSkillRepository.findByUserId(userId)
                .stream()
                .collect(Collectors.toMap(UserSkill::getSkillCode, s -> s, (a, b) -> a));

        Set<String> unlockedCodes = userMap.values().stream()
                .filter(s -> s.getStatus() == Enums.SkillStatus.UNLOCKED)
                .map(UserSkill::getSkillCode)
                .collect(Collectors.toSet());

        List<Map<String, Object>> nodes = new ArrayList<>();
        for (SkillCatalog item : catalog) {
            UserSkill us = userMap.get(item.getCode());
            boolean prereqsMet = item.getPrerequisites().stream().allMatch(unlockedCodes::contains);
            Enums.SkillStatus status = us != null ? us.getStatus() : Enums.SkillStatus.LOCKED;

            Map<String, Object> node = new LinkedHashMap<>();
            node.put("code", item.getCode());
            node.put("treeCategory", item.getTreeCategory());
            node.put("treeDisplayName", item.getTreeCategory().getDisplayName());
            node.put("name", item.getName());
            node.put("description", item.getDescription());
            node.put("tier", item.getTier());
            node.put("prerequisites", item.getPrerequisites());
            node.put("prerequisitesMet", prereqsMet);
            node.put("learningMilestones", item.getLearningMilestones());
            node.put("practicalChallenge", item.getPracticalChallenge());
            node.put("assessmentQuestion", item.getAssessmentQuestion());
            node.put("assessmentCriteria", item.getAssessmentCriteria());
            node.put("xpReward", item.getXpReward());
            node.put("targetAttribute", item.getTargetAttribute());
            node.put("status", status);
            node.put("unlockedAt", us != null ? us.getUnlockedAt() : null);
            node.put("completionEvidence", us != null ? us.getCompletionEvidence() : null);
            nodes.add(node);
        }
        return nodes;
    }

    public Map<String, Object> getProgressSummary(String userId) {
        List<SkillCatalog> catalog = getCatalog();
        Set<String> unlockedCodes = userSkillRepository.findByUserId(userId).stream()
                .filter(s -> s.getStatus() == Enums.SkillStatus.UNLOCKED)
                .map(UserSkill::getSkillCode)
                .collect(Collectors.toSet());

        Map<String, Map<String, Object>> byTree = new LinkedHashMap<>();
        for (Enums.SkillTreeCategory cat : Enums.SkillTreeCategory.values()) {
            List<SkillCatalog> treeSkills = catalog.stream().filter(s -> s.getTreeCategory() == cat).toList();
            long unlocked = treeSkills.stream().filter(s -> unlockedCodes.contains(s.getCode())).count();
            double pct = treeSkills.isEmpty() ? 0.0 : Math.round((unlocked * 1000.0) / treeSkills.size()) / 10.0;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("treeCategory", cat);
            row.put("displayName", cat.getDisplayName());
            row.put("total", treeSkills.size());
            row.put("unlocked", unlocked);
            row.put("percentage", pct);
            byTree.put(cat.name(), row);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalSkills", catalog.size());
        res.put("totalUnlocked", unlockedCodes.size());
        res.put("trees", byTree.values());
        return res;
    }

    public Map<String, Object> unlockSkill(String userId, String skillCode, RpgDtos.UnlockSkillRequest req) {
        SkillCatalog skill = skillCatalogRepository.findByCode(skillCode)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Skill not found: " + skillCode));

        UserSkill existing = userSkillRepository.findByUserIdAndSkillCode(userId, skillCode).orElse(null);
        if (existing != null && existing.getStatus() == Enums.SkillStatus.UNLOCKED) {
            throw new BusinessException(HttpStatus.CONFLICT, "Skill is already unlocked");
        }

        // Enforce prerequisite verification (XP alone NEVER unlocks skills)
        Set<String> unlockedCodes = userSkillRepository.findByUserId(userId).stream()
                .filter(s -> s.getStatus() == Enums.SkillStatus.UNLOCKED)
                .map(UserSkill::getSkillCode)
                .collect(Collectors.toSet());

        List<String> missingPrereqs = skill.getPrerequisites().stream()
                .filter(p -> !unlockedCodes.contains(p))
                .toList();
        if (!missingPrereqs.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Prerequisites must be unlocked with demonstrated mastery first: " + String.join(", ", missingPrereqs));
        }

        UserSkill userSkill = existing != null ? existing : new UserSkill();
        userSkill.setUserId(userId);
        userSkill.setSkillCode(skillCode);
        userSkill.setStatus(Enums.SkillStatus.UNLOCKED);
        userSkill.setCompletedMilestones(req.completedMilestones() != null ? req.completedMilestones() : skill.getLearningMilestones());
        userSkill.setChallengeSubmission(req.challengeSubmission().trim());
        userSkill.setAssessmentAnswer(req.assessmentAnswer().trim());
        userSkill.setCompletionEvidence(req.completionEvidence().trim());
        userSkill.setUnlockedAt(Instant.now());
        userSkillRepository.save(userSkill);

        String evidence = "Skill [" + skill.getName() + "] challenge: " + req.challengeSubmission().trim()
                + " | Assessment: " + req.assessmentAnswer().trim();
        XpTransaction tx = xpLedgerService.awardVerifiedXp(
                userId,
                null,
                skillCode,
                Enums.ActivityCategory.SKILL_ASSESSMENT,
                skill.getXpReward(),
                evidence,
                "SKILL-" + userId + "-" + skillCode,
                "Unlocked skill: " + skill.getName()
        );

        var unlockedAchievements = achievementService.evaluateAndUnlock(userId);
        auditLogService.record(userId, "SKILL_UNLOCKED", "user_skills", userSkill.getId(),
                "Unlocked " + skill.getName() + " with practical challenge & assessment");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userSkill", userSkill);
        result.put("xpTransaction", tx);
        result.put("newlyUnlockedAchievements", unlockedAchievements);
        return result;
    }
}
