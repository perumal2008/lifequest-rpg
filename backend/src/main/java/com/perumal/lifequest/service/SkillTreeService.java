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
    private final AttributeService attributeService;

    public SkillTreeService(SkillCatalogRepository skillCatalogRepository,
                            UserSkillRepository userSkillRepository,
                            XpLedgerService xpLedgerService,
                            AchievementService achievementService,
                            AuditLogService auditLogService,
                            AttributeService attributeService) {
        this.skillCatalogRepository = skillCatalogRepository;
        this.userSkillRepository = userSkillRepository;
        this.xpLedgerService = xpLedgerService;
        this.achievementService = achievementService;
        this.auditLogService = auditLogService;
        this.attributeService = attributeService;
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
                .filter(s -> !s.isDeleted() && s.getStatus() == Enums.SkillStatus.UNLOCKED)
                .map(UserSkill::getSkillCode)
                .collect(Collectors.toSet());

        Set<String> deletedCodes = userMap.values().stream()
                .filter(UserSkill::isDeleted)
                .map(UserSkill::getSkillCode)
                .collect(Collectors.toSet());

        List<Map<String, Object>> nodes = new ArrayList<>();
        for (SkillCatalog item : catalog) {
            UserSkill us = userMap.get(item.getCode());
            if (us != null && us.isDeleted()) {
                continue;
            }
            List<String> activePrereqs = item.getPrerequisites().stream()
                    .filter(p -> !deletedCodes.contains(p))
                    .toList();
            boolean prereqsMet = activePrereqs.stream().allMatch(unlockedCodes::contains);
            Enums.SkillStatus status = us != null ? us.getStatus() : Enums.SkillStatus.LOCKED;

            Map<String, Object> node = new LinkedHashMap<>();
            node.put("code", item.getCode());
            node.put("treeCategory", item.getTreeCategory());
            node.put("treeDisplayName", item.getTreeCategory().getDisplayName());
            node.put("name", item.getName());
            node.put("description", item.getDescription());
            node.put("tier", item.getTier());
            node.put("prerequisites", activePrereqs);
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
        List<UserSkill> userSkills = userSkillRepository.findByUserId(userId);
        Set<String> deletedCodes = userSkills.stream()
                .filter(UserSkill::isDeleted)
                .map(UserSkill::getSkillCode)
                .collect(Collectors.toSet());
        Set<String> unlockedCodes = userSkills.stream()
                .filter(s -> !s.isDeleted() && s.getStatus() == Enums.SkillStatus.UNLOCKED)
                .map(UserSkill::getSkillCode)
                .collect(Collectors.toSet());

        List<SkillCatalog> activeCatalog = catalog.stream()
                .filter(s -> !deletedCodes.contains(s.getCode()))
                .toList();

        Map<String, Map<String, Object>> byTree = new LinkedHashMap<>();
        for (Enums.SkillTreeCategory cat : Enums.SkillTreeCategory.values()) {
            List<SkillCatalog> treeSkills = activeCatalog.stream().filter(s -> s.getTreeCategory() == cat).toList();
            if (treeSkills.isEmpty()) {
                continue;
            }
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
        res.put("totalSkills", activeCatalog.size());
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

        // Enforce prerequisite verification (deleted prerequisites are treated as waived for this user)
        List<UserSkill> userSkills = userSkillRepository.findByUserId(userId);
        Set<String> unlockedCodes = userSkills.stream()
                .filter(s -> !s.isDeleted() && s.getStatus() == Enums.SkillStatus.UNLOCKED)
                .map(UserSkill::getSkillCode)
                .collect(Collectors.toSet());
        Set<String> deletedCodes = userSkills.stream()
                .filter(UserSkill::isDeleted)
                .map(UserSkill::getSkillCode)
                .collect(Collectors.toSet());

        List<String> missingPrereqs = skill.getPrerequisites().stream()
                .filter(p -> !deletedCodes.contains(p) && !unlockedCodes.contains(p))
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

        if (skill.getTargetAttribute() != null) {
            attributeService.awardProgressionFromCompletion(
                    userId,
                    skill.getTargetAttribute(),
                    skill.getXpReward(),
                    "Unlocked skill: " + skill.getName()
            );
        }

        var unlockedAchievements = achievementService.evaluateAndUnlock(userId);
        auditLogService.record(userId, "SKILL_UNLOCKED", "user_skills", userSkill.getId(),
                "Unlocked " + skill.getName() + " with practical challenge & assessment");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userSkill", userSkill);
        result.put("xpTransaction", tx);
        result.put("newlyUnlockedAchievements", unlockedAchievements);
        return result;
    }

    /** Marks a default/preloaded skill deleted for this user only, preserving historical XP records. */
    public Map<String, Object> deleteDefaultSkill(String userId, String skillCode) {
        SkillCatalog skill = skillCatalogRepository.findByCode(skillCode)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Default skill not found: " + skillCode));

        UserSkill userSkill = userSkillRepository.findByUserIdAndSkillCode(userId, skillCode)
                .orElseGet(UserSkill::new);
        if (userSkill.getId() == null) {
            userSkill.setUserId(userId);
            userSkill.setSkillCode(skillCode);
        }
        userSkill.setDeleted(true);
        userSkill.setDeletedAt(Instant.now());
        userSkillRepository.save(userSkill);

        auditLogService.record(userId, "DEFAULT_SKILL_DELETED", "user_skills", userSkill.getId(),
                "Deleted default skill " + skill.getName() + " (" + skillCode + ") for user");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", skillCode);
        result.put("name", skill.getName());
        result.put("deleted", true);
        result.put("progress", getProgressSummary(userId));
        return result;
    }

    /** Marks every skill in a standard/default catalog tree as deleted for this user only, preserving global catalog and historical XP. */
    public Map<String, Object> deleteDefaultTree(String userId, Enums.SkillTreeCategory category) {
        List<SkillCatalog> treeSkills = getCatalog().stream()
                .filter(s -> s.getTreeCategory() == category)
                .toList();
        if (treeSkills.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "Skill tree not found: " + category);
        }

        Instant now = Instant.now();
        int deletedCount = 0;
        for (SkillCatalog skill : treeSkills) {
            UserSkill userSkill = userSkillRepository.findByUserIdAndSkillCode(userId, skill.getCode())
                    .orElseGet(UserSkill::new);
            if (userSkill.getId() == null) {
                userSkill.setUserId(userId);
                userSkill.setSkillCode(skill.getCode());
            }
            if (!userSkill.isDeleted()) {
                deletedCount++;
            }
            userSkill.setDeleted(true);
            userSkill.setDeletedAt(now);
            userSkillRepository.save(userSkill);
        }

        auditLogService.record(userId, "DEFAULT_TREE_DELETED", "user_skills", category.name(),
                "Deleted default skill tree " + category.getDisplayName() + " (" + deletedCount + " skills) for user");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("treeCategory", category.name());
        result.put("displayName", category.getDisplayName());
        result.put("deleted", true);
        result.put("deletedSkillCount", deletedCount);
        result.put("progress", getProgressSummary(userId));
        return result;
    }
}
