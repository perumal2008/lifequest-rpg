package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.CharacterAttribute;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.Mission;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.model.SkillBranch;
import com.perumal.lifequest.model.SkillCatalog;
import com.perumal.lifequest.model.SkillNode;
import com.perumal.lifequest.model.SkillTree;
import com.perumal.lifequest.model.UserSkill;
import com.perumal.lifequest.repository.CharacterAttributeRepository;
import com.perumal.lifequest.repository.MissionRepository;
import com.perumal.lifequest.repository.PlayerProfileRepository;
import com.perumal.lifequest.repository.SkillCatalogRepository;
import com.perumal.lifequest.repository.SkillTreeRepository;
import com.perumal.lifequest.repository.UserSkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AttributeService {

    private final CharacterAttributeRepository attributeRepository;
    private final PlayerProfileRepository profileRepository;
    private final PlayerProfileService playerProfileService;
    private final AuditLogService auditLogService;
    private final SkillCatalogRepository skillCatalogRepository;
    private final UserSkillRepository userSkillRepository;
    private final SkillTreeRepository skillTreeRepository;
    private final MissionRepository missionRepository;

    private static final Map<Enums.AttributeKey, List<Enums.SkillTreeCategory>> ATTR_TO_TREES = new EnumMap<>(Enums.AttributeKey.class);
    static {
        ATTR_TO_TREES.put(Enums.AttributeKey.ACADEMIC_INTELLIGENCE, List.of(Enums.SkillTreeCategory.KNOWLEDGE, Enums.SkillTreeCategory.COMPUTER_SCIENCE));
        ATTR_TO_TREES.put(Enums.AttributeKey.GENERAL_KNOWLEDGE, List.of(Enums.SkillTreeCategory.KNOWLEDGE, Enums.SkillTreeCategory.TAMIL_NADU));
        ATTR_TO_TREES.put(Enums.AttributeKey.MEMORY, List.of(Enums.SkillTreeCategory.KNOWLEDGE, Enums.SkillTreeCategory.PSYCHOLOGY));
        ATTR_TO_TREES.put(Enums.AttributeKey.CONCENTRATION, List.of(Enums.SkillTreeCategory.PRODUCTIVITY, Enums.SkillTreeCategory.PSYCHOLOGY));
        ATTR_TO_TREES.put(Enums.AttributeKey.CRITICAL_THINKING, List.of(Enums.SkillTreeCategory.KNOWLEDGE, Enums.SkillTreeCategory.APTITUDE));
        ATTR_TO_TREES.put(Enums.AttributeKey.LOGICAL_REASONING, List.of(Enums.SkillTreeCategory.APTITUDE, Enums.SkillTreeCategory.COMPUTER_SCIENCE));
        ATTR_TO_TREES.put(Enums.AttributeKey.PROBLEM_SOLVING, List.of(Enums.SkillTreeCategory.APTITUDE, Enums.SkillTreeCategory.PROGRAMMING));
        ATTR_TO_TREES.put(Enums.AttributeKey.LEARNING_SPEED, List.of(Enums.SkillTreeCategory.KNOWLEDGE, Enums.SkillTreeCategory.PRODUCTIVITY));

        ATTR_TO_TREES.put(Enums.AttributeKey.GENERAL_STUDIES, List.of(Enums.SkillTreeCategory.TAMIL_NADU, Enums.SkillTreeCategory.KNOWLEDGE));
        ATTR_TO_TREES.put(Enums.AttributeKey.TAMIL_LANGUAGE, List.of(Enums.SkillTreeCategory.TAMIL_NADU, Enums.SkillTreeCategory.COMMUNICATION));
        ATTR_TO_TREES.put(Enums.AttributeKey.ENGLISH_LANGUAGE, List.of(Enums.SkillTreeCategory.COMMUNICATION, Enums.SkillTreeCategory.KNOWLEDGE));
        ATTR_TO_TREES.put(Enums.AttributeKey.QUANTITATIVE_APTITUDE, List.of(Enums.SkillTreeCategory.APTITUDE));
        ATTR_TO_TREES.put(Enums.AttributeKey.MENTAL_ABILITY, List.of(Enums.SkillTreeCategory.APTITUDE));
        ATTR_TO_TREES.put(Enums.AttributeKey.CURRENT_AFFAIRS, List.of(Enums.SkillTreeCategory.TAMIL_NADU, Enums.SkillTreeCategory.KNOWLEDGE));
        ATTR_TO_TREES.put(Enums.AttributeKey.EXAM_ACCURACY, List.of(Enums.SkillTreeCategory.TAMIL_NADU, Enums.SkillTreeCategory.APTITUDE));
        ATTR_TO_TREES.put(Enums.AttributeKey.EXAM_SPEED, List.of(Enums.SkillTreeCategory.TAMIL_NADU, Enums.SkillTreeCategory.APTITUDE));

        ATTR_TO_TREES.put(Enums.AttributeKey.STRENGTH, List.of(Enums.SkillTreeCategory.PHYSICAL));
        ATTR_TO_TREES.put(Enums.AttributeKey.STAMINA, List.of(Enums.SkillTreeCategory.PHYSICAL));
        ATTR_TO_TREES.put(Enums.AttributeKey.ENDURANCE, List.of(Enums.SkillTreeCategory.PHYSICAL));
        ATTR_TO_TREES.put(Enums.AttributeKey.AGILITY, List.of(Enums.SkillTreeCategory.PHYSICAL));
        ATTR_TO_TREES.put(Enums.AttributeKey.FLEXIBILITY, List.of(Enums.SkillTreeCategory.PHYSICAL));
        ATTR_TO_TREES.put(Enums.AttributeKey.VITALITY, List.of(Enums.SkillTreeCategory.PHYSICAL));
        ATTR_TO_TREES.put(Enums.AttributeKey.RECOVERY, List.of(Enums.SkillTreeCategory.PHYSICAL));
        ATTR_TO_TREES.put(Enums.AttributeKey.PHYSICAL_CONSISTENCY, List.of(Enums.SkillTreeCategory.PHYSICAL, Enums.SkillTreeCategory.PRODUCTIVITY));
        ATTR_TO_TREES.put(Enums.AttributeKey.PHYSICAL_FITNESS, List.of(Enums.SkillTreeCategory.PHYSICAL));

        ATTR_TO_TREES.put(Enums.AttributeKey.DISCIPLINE, List.of(Enums.SkillTreeCategory.PRODUCTIVITY, Enums.SkillTreeCategory.PERSONAL_DEVELOPMENT));
        ATTR_TO_TREES.put(Enums.AttributeKey.CONSISTENCY, List.of(Enums.SkillTreeCategory.PRODUCTIVITY, Enums.SkillTreeCategory.PERSONAL_DEVELOPMENT));
        ATTR_TO_TREES.put(Enums.AttributeKey.COMMUNICATION, List.of(Enums.SkillTreeCategory.COMMUNICATION, Enums.SkillTreeCategory.PERSONAL_DEVELOPMENT));
        ATTR_TO_TREES.put(Enums.AttributeKey.CREATIVITY, List.of(Enums.SkillTreeCategory.PERSONAL_DEVELOPMENT, Enums.SkillTreeCategory.FULL_STACK));
        ATTR_TO_TREES.put(Enums.AttributeKey.TIME_MANAGEMENT, List.of(Enums.SkillTreeCategory.PRODUCTIVITY, Enums.SkillTreeCategory.PERSONAL_DEVELOPMENT));
        ATTR_TO_TREES.put(Enums.AttributeKey.FINANCIAL_KNOWLEDGE, List.of(Enums.SkillTreeCategory.FINANCE));
        ATTR_TO_TREES.put(Enums.AttributeKey.EMOTIONAL_INTELLIGENCE, List.of(Enums.SkillTreeCategory.PSYCHOLOGY, Enums.SkillTreeCategory.PERSONAL_DEVELOPMENT));
        ATTR_TO_TREES.put(Enums.AttributeKey.CAREER_READINESS, List.of(Enums.SkillTreeCategory.PERSONAL_DEVELOPMENT, Enums.SkillTreeCategory.COMMUNICATION));
        ATTR_TO_TREES.put(Enums.AttributeKey.PROGRAMMING_SKILLS, List.of(Enums.SkillTreeCategory.PROGRAMMING, Enums.SkillTreeCategory.COMPUTER_SCIENCE));
        ATTR_TO_TREES.put(Enums.AttributeKey.CYBERSECURITY, List.of(Enums.SkillTreeCategory.CYBERSECURITY, Enums.SkillTreeCategory.COMPUTER_SCIENCE));
        ATTR_TO_TREES.put(Enums.AttributeKey.AI_AND_MACHINE_LEARNING, List.of(Enums.SkillTreeCategory.AI_ML_LLMS, Enums.SkillTreeCategory.PROGRAMMING));
        ATTR_TO_TREES.put(Enums.AttributeKey.FULL_STACK_DEVELOPMENT, List.of(Enums.SkillTreeCategory.FULL_STACK, Enums.SkillTreeCategory.PROGRAMMING));
    }

    public AttributeService(CharacterAttributeRepository attributeRepository,
                            PlayerProfileRepository profileRepository,
                            PlayerProfileService playerProfileService,
                            AuditLogService auditLogService,
                            SkillCatalogRepository skillCatalogRepository,
                            UserSkillRepository userSkillRepository,
                            SkillTreeRepository skillTreeRepository,
                            MissionRepository missionRepository) {
        this.attributeRepository = attributeRepository;
        this.profileRepository = profileRepository;
        this.playerProfileService = playerProfileService;
        this.auditLogService = auditLogService;
        this.skillCatalogRepository = skillCatalogRepository;
        this.userSkillRepository = userSkillRepository;
        this.skillTreeRepository = skillTreeRepository;
        this.missionRepository = missionRepository;
    }

    public List<CharacterAttribute> getAllForUser(String userId) {
        List<CharacterAttribute> existing = attributeRepository.findByUserIdOrderByAttributeKeyAsc(userId);
        Set<Enums.AttributeKey> present = new HashSet<>();
        for (CharacterAttribute attr : existing) {
            present.add(attr.getAttributeKey());
        }
        List<CharacterAttribute> toCreate = new ArrayList<>();
        for (Enums.AttributeKey key : Enums.AttributeKey.values()) {
            if (!present.contains(key)) {
                CharacterAttribute attr = new CharacterAttribute();
                attr.setUserId(userId);
                attr.setAttributeKey(key);
                attr.setDisplayName(key.getDisplayName());
                attr.setCurrentScore(null);
                attr.setStatus(Enums.AttributeStatus.UNKNOWN);
                attr.setDeleted(false);
                toCreate.add(attr);
            }
        }
        if (!toCreate.isEmpty()) {
            attributeRepository.saveAll(toCreate);
        }
        return attributeRepository.findByUserIdAndDeletedFalseOrderByAttributeKeyAsc(userId);
    }

    public List<CharacterAttribute> getDeletedForUser(String userId) {
        return attributeRepository.findByUserIdAndDeletedTrueOrderByAttributeKeyAsc(userId);
    }

    public CharacterAttribute deleteAttribute(String userId, Enums.AttributeKey key) {
        CharacterAttribute attr = attributeRepository.findByUserIdAndAttributeKey(userId, key)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Attribute not found"));
        if (attr.isDeleted()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Attribute is already deleted");
        }
        attr.setDeleted(true);
        attr.setDeletedAt(Instant.now());
        CharacterAttribute saved = attributeRepository.save(attr);

        PlayerProfile profile = profileRepository.findByUserId(userId).orElse(null);
        if (profile != null) {
            playerProfileService.refreshHonestAssessmentSummary(userId, profile);
            profileRepository.save(profile);
        }
        auditLogService.record(userId, "ATTRIBUTE_DELETED", "attributes", saved.getId(),
                "Soft-deleted attribute " + key.name() + " (progression history preserved)");
        return saved;
    }

    public CharacterAttribute restoreAttribute(String userId, String rawAttributeKey) {
        if (rawAttributeKey == null || rawAttributeKey.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "attributeKey is required to restore a deleted attribute");
        }
        Enums.AttributeKey key;
        try {
            key = Enums.AttributeKey.valueOf(rawAttributeKey.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Arbitrary attribute creation is not permitted. Only previously deleted attributes can be restored.");
        }

        CharacterAttribute attr = attributeRepository.findByUserIdAndAttributeKey(userId, key)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND,
                        "Deleted attribute not found for this account."));

        if (!attr.isDeleted()) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    attr.getDisplayName() + " is already active and cannot be restored twice.");
        }

        attr.setDeleted(false);
        attr.setDeletedAt(null);
        CharacterAttribute saved = attributeRepository.save(attr);

        PlayerProfile profile = profileRepository.findByUserId(userId).orElse(null);
        if (profile != null) {
            playerProfileService.refreshHonestAssessmentSummary(userId, profile);
            profileRepository.save(profile);
        }
        auditLogService.record(userId, "ATTRIBUTE_RESTORED", "attributes", saved.getId(),
                "Restored previously deleted attribute " + key.name());
        return saved;
    }

    /**
     * Backend-authoritative attribute progression called only on verified mission or skill completion.
     * Never awards points for incomplete, cancelled, or duplicate requests.
     */
    public void awardProgressionFromCompletion(String userId, Enums.AttributeKey key, long xpDelta, String sourceLabel) {
        if (key == null || xpDelta <= 0) return;
        CharacterAttribute attr = attributeRepository.findByUserIdAndAttributeKey(userId, key).orElse(null);
        if (attr == null || attr.isDeleted()) {
            return;
        }
        Instant now = Instant.now();
        Integer previous = attr.getCurrentScore();
        long nextAttrXp = Math.max(0L, attr.getAttributeXp()) + xpDelta;
        attr.setAttributeXp(nextAttrXp);

        int scoreGain = Math.max(1, (int) Math.min(5L, Math.max(1L, xpDelta / 20L)));
        int nextScore = previous == null
                ? Math.min(100, 15 + scoreGain)
                : Math.min(100, previous + scoreGain);

        CharacterAttribute.AttributeDelta delta = new CharacterAttribute.AttributeDelta();
        delta.setFromScore(previous);
        delta.setToScore(nextScore);
        delta.setReason(sourceLabel != null ? sourceLabel : "Verified activity completion");
        delta.setEvidence(sourceLabel != null ? sourceLabel : "Verified progression");
        delta.setMethod("VERIFIED_COMPLETION");
        delta.setAssessedAt(now);

        attr.setPreviousScore(previous);
        attr.setCurrentScore(nextScore);
        if (attr.getStatus() == Enums.AttributeStatus.UNKNOWN) {
            attr.setStatus(Enums.AttributeStatus.ESTIMATED);
        }
        attr.setAssessmentDate(now);
        attr.setAssessmentMethod("VERIFIED_COMPLETION");
        attr.getImprovementHistory().add(delta);
        attr.setNextMilestone("Reach " + Math.min(100, nextScore + 10) + "/100 via connected missions & skill mastery");
        attributeRepository.save(attr);
    }

    public Map<String, Object> getAttributeDetail(String userId, Enums.AttributeKey key) {
        getAllForUser(userId); // ensure user attributes are initialized safely
        CharacterAttribute attr = attributeRepository.findByUserIdAndAttributeKey(userId, key)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Attribute not found"));
        if (attr.isDeleted()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "Attribute is currently deleted. Restore it first to inspect.");
        }

        List<Enums.SkillTreeCategory> relatedCategories = new ArrayList<>(
                ATTR_TO_TREES.getOrDefault(key, List.of(Enums.SkillTreeCategory.KNOWLEDGE)));

        List<SkillCatalog> allCatalog = skillCatalogRepository.findAllByOrderByTreeCategoryAscTierAsc();
        for (SkillCatalog item : allCatalog) {
            if (item.getTargetAttribute() == key && item.getTreeCategory() != null
                    && !relatedCategories.contains(item.getTreeCategory())) {
                relatedCategories.add(item.getTreeCategory());
            }
        }

        List<UserSkill> userSkills = userSkillRepository.findByUserId(userId);
        Set<String> unlockedCodes = userSkills.stream()
                .filter(s -> !s.isDeleted() && s.getStatus() == Enums.SkillStatus.UNLOCKED)
                .map(UserSkill::getSkillCode)
                .collect(Collectors.toSet());
        Set<String> deletedCodes = userSkills.stream()
                .filter(UserSkill::isDeleted)
                .map(UserSkill::getSkillCode)
                .collect(Collectors.toSet());

        // Section D: Connected Standard & Custom Skill Trees
        List<Map<String, Object>> connectedTrees = new ArrayList<>();
        List<Map<String, Object>> nextActions = new ArrayList<>();

        for (Enums.SkillTreeCategory cat : relatedCategories) {
            List<SkillCatalog> treeSkills = allCatalog.stream()
                    .filter(s -> s.getTreeCategory() == cat && !deletedCodes.contains(s.getCode()))
                    .sorted(Comparator.comparingInt(SkillCatalog::getTier).thenComparing(SkillCatalog::getName))
                    .toList();
            if (treeSkills.isEmpty()) continue;

            int completed = (int) treeSkills.stream().filter(s -> unlockedCodes.contains(s.getCode())).count();
            int total = treeSkills.size();
            int pct = total > 0 ? (int) Math.round((completed * 100.0) / total) : 0;

            SkillCatalog nextSkill = treeSkills.stream()
                    .filter(s -> !unlockedCodes.contains(s.getCode()))
                    .findFirst()
                    .orElse(null);

            Map<String, Object> treeCard = new LinkedHashMap<>();
            treeCard.put("treeId", cat.name());
            treeCard.put("treeName", cat.getDisplayName());
            treeCard.put("isCustom", false);
            treeCard.put("completedSkills", completed);
            treeCard.put("totalSkills", total);
            treeCard.put("progressPercent", pct);
            treeCard.put("nextAvailableSkill", nextSkill != null ? nextSkill.getName() : "All skills mastered");
            treeCard.put("unlockRequirements", nextSkill != null && !nextSkill.getPrerequisites().isEmpty()
                    ? "Requires: " + String.join(", ", nextSkill.getPrerequisites())
                    : "No prerequisites — ready to unlock");
            treeCard.put("recommendedNextStep", nextSkill != null
                    ? "Complete practical challenge for \"" + nextSkill.getName() + "\" (+" + nextSkill.getXpReward() + " XP)"
                    : "Review mastered skills or explore advanced custom trees");
            treeCard.put("route", "/skills");
            connectedTrees.add(treeCard);

            if (nextSkill != null && nextActions.size() < 4) {
                Map<String, Object> act = new LinkedHashMap<>();
                act.put("type", "SKILL_TREE");
                act.put("title", "Continue " + cat.getDisplayName() + ": " + nextSkill.getName());
                act.put("detail", nextSkill.getPracticalChallenge() != null ? nextSkill.getPracticalChallenge() : nextSkill.getDescription());
                act.put("route", "/skills");
                nextActions.add(act);
            }
        }

        // Custom skill trees owned by user matching attribute name or connected categories
        String attrNeedle = key.getDisplayName().toLowerCase(Locale.ROOT);
        Set<String> catNames = relatedCategories.stream().map(c -> c.getDisplayName().toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        List<SkillTree> customTrees = skillTreeRepository.findByUserIdAndArchivedOrderByUpdatedAtDesc(userId, false);
        for (SkillTree ct : customTrees) {
            String hay = ((ct.getName() != null ? ct.getName() : "") + " " +
                    (ct.getDescription() != null ? ct.getDescription() : "") + " " +
                    (ct.getSourceCategory() != null ? ct.getSourceCategory() : "")).toLowerCase(Locale.ROOT);
            boolean matches = hay.contains(attrNeedle) || catNames.stream().anyMatch(hay::contains);
            if (!matches) continue;

            List<SkillNode> nodes = ct.getBranches().stream()
                    .filter(b -> b.getNodes() != null)
                    .flatMap(b -> b.getNodes().stream())
                    .toList();
            int completed = (int) nodes.stream().filter(n -> "COMPLETED".equalsIgnoreCase(n.getStatus()) || "MASTERED".equalsIgnoreCase(n.getStatus())).count();
            int total = nodes.size();
            SkillNode nextNode = nodes.stream()
                    .filter(n -> !"COMPLETED".equalsIgnoreCase(n.getStatus()) && !"MASTERED".equalsIgnoreCase(n.getStatus()))
                    .findFirst().orElse(null);

            Map<String, Object> ctCard = new LinkedHashMap<>();
            ctCard.put("treeId", ct.getId());
            ctCard.put("treeName", ct.getName());
            ctCard.put("isCustom", true);
            ctCard.put("completedSkills", completed);
            ctCard.put("totalSkills", total);
            ctCard.put("progressPercent", total > 0 ? (int) Math.round((completed * 100.0) / total) : 0);
            ctCard.put("nextAvailableSkill", nextNode != null ? nextNode.getSkillName() : "All lessons completed");
            ctCard.put("unlockRequirements", nextNode != null && nextNode.getPrerequisites() != null && !nextNode.getPrerequisites().isEmpty()
                    ? "Requires: " + String.join(", ", nextNode.getPrerequisites())
                    : "Available now");
            ctCard.put("recommendedNextStep", nextNode != null
                    ? "Study \"" + nextNode.getSkillName() + "\" inside " + ct.getName()
                    : "Tree mastery achieved");
            ctCard.put("route", "/skills");
            connectedTrees.add(ctCard);
        }

        // Section C: Incomplete/Active Missions targeting this attribute or connected trees
        List<Mission> userMissions = missionRepository.findByUserId(userId);
        for (Mission m : userMissions) {
            if (m.getStatus() != Enums.MissionStatus.AVAILABLE && m.getStatus() != Enums.MissionStatus.ACTIVE) {
                continue;
            }
            boolean matchAttr = m.getTargetAttribute() == key
                    || (m.getSkillTreeCategory() != null && relatedCategories.contains(m.getSkillTreeCategory()));
            if (!matchAttr) continue;

            Map<String, Object> act = new LinkedHashMap<>();
            act.put("type", "MISSION");
            act.put("title", "Complete mission: " + m.getTitle() + " (+" + m.getXpReward() + " XP)");
            act.put("detail", m.getObjective() != null ? m.getObjective() : m.getDescription());
            act.put("route", "/missions");
            nextActions.add(0, act);
            if (nextActions.size() >= 5) break;
        }

        if (nextActions.isEmpty()) {
            Map<String, Object> assessAct = new LinkedHashMap<>();
            assessAct.put("type", "ASSESSMENT");
            assessAct.put("title", "Submit a practical assessment with concrete evidence");
            assessAct.put("detail", "No pending missions target " + key.getDisplayName() + " yet. Submit practical challenge or project evidence to calibrate your score.");
            assessAct.put("route", "/attributes");
            nextActions.add(assessAct);
        }

        // Section A: Overview
        long attrXp = Math.max(0L, attr.getAttributeXp());
        long xpIntoLevel = attrXp % 100L;
        long xpForNextLevel = 100L;
        int lv = attr.getAttributeLevel();

        List<CharacterAttribute.AttributeDelta> history = new ArrayList<>(attr.getImprovementHistory());
        history.sort(Comparator.comparing(CharacterAttribute.AttributeDelta::getAssessedAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
        List<CharacterAttribute.AttributeDelta> recentActivity = history.stream().limit(8).toList();

        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("attributeKey", attr.getAttributeKey().name());
        overview.put("displayName", attr.getDisplayName());
        overview.put("description", describeAttribute(key));
        overview.put("currentScore", attr.getCurrentScore());
        overview.put("previousScore", attr.getPreviousScore());
        overview.put("status", attr.getStatus().name());
        overview.put("attributeLevel", lv);
        overview.put("attributeRank", attr.getAttributeRank());
        overview.put("attributeXp", attrXp);
        overview.put("xpIntoLevel", xpIntoLevel);
        overview.put("xpForNextLevel", xpForNextLevel);
        overview.put("progressPercent", attr.getCurrentScore() != null ? attr.getCurrentScore() : (int) xpIntoLevel);
        overview.put("nextMilestone", attr.getNextMilestone());
        overview.put("recentActivity", recentActivity);

        // Section B: How Your Score Works
        Set<String> treeNames = relatedCategories.stream()
                .map(Enums.SkillTreeCategory::getDisplayName)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Map<String, Object> howScoreWorks = new LinkedHashMap<>();
        howScoreWorks.put("explanation", "Your " + attr.getDisplayName()
                + " attribute improves when you complete eligible missions targeting " + attr.getDisplayName()
                + ", master connected skills in " + String.join(", ", treeNames)
                + ", or submit verified practical assessment evidence.");
        howScoreWorks.put("eligibleSkillCategories", new ArrayList<>(treeNames));
        howScoreWorks.put("rules", List.of(
                "Completed eligible missions targeting " + attr.getDisplayName() + " award backend-verified attribute XP and score progression.",
                "Unlocking or mastering connected skill-tree nodes updates " + attr.getDisplayName() + " automatically on the backend.",
                "Incomplete, postponed, or cancelled missions never award attribute points.",
                "Duplicate completion requests are strictly blocked by backend idempotency."
        ));

        // Section E: Progression Pipeline
        List<Map<String, String>> pipeline = List.of(
                Map.of("step", "CURRENT SCORE", "detail", attr.getCurrentScore() == null ? "UNKNOWN (awaiting evidence)" : attr.getCurrentScore() + "/100 · Lv." + lv),
                Map.of("step", "ELIGIBLE ACTIVITIES", "detail", String.join(", ", treeNames) + " skills & targeted missions"),
                Map.of("step", "MISSION / SKILL COMPLETION", "detail", "Submit concrete completion evidence"),
                Map.of("step", "BACKEND SCORE UPDATE", "detail", "Authoritative, duplicate-protected progression calculation"),
                Map.of("step", "NEXT ATTRIBUTE LEVEL", "detail", "Lv." + (lv + 1) + " · " + attr.getNextMilestone())
        );

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("overview", overview);
        result.put("howScoreWorks", howScoreWorks);
        result.put("recommendedNextActions", nextActions);
        result.put("connectedSkillTrees", connectedTrees);
        result.put("progressionPipeline", pipeline);
        return result;
    }

    private String describeAttribute(Enums.AttributeKey key) {
        return switch (key) {
            case ACADEMIC_INTELLIGENCE -> "Measures structured academic comprehension, conceptual synthesis, and formal study depth.";
            case GENERAL_KNOWLEDGE -> "Tracks breadth of factual mastery across history, civics, science, and foundational world knowledge.";
            case MEMORY -> "Reflects recall accuracy, spaced-repetition retention, and multi-topic factual retrieval.";
            case CONCENTRATION -> "Represents sustained deep-focus stamina during uninterrupted study and problem-solving blocks.";
            case CRITICAL_THINKING -> "Evaluates analytical reasoning, evidence evaluation, and sound judgment under complexity.";
            case LOGICAL_REASONING -> "Tracks deductive and inductive pattern recognition across technical and aptitude challenges.";
            case PROBLEM_SOLVING -> "Measures ability to decompose unfamiliar problems and execute verified solutions.";
            case LEARNING_SPEED -> "Reflects efficiency in absorbing new concepts and translating them into practical output.";
            case GENERAL_STUDIES -> "Tracks TNPSC General Studies coverage across Polity, History, Geography, Economy, and Science.";
            case TAMIL_LANGUAGE -> "Measures General Tamil proficiency, literature familiarity, and grammar accuracy.";
            case ENGLISH_LANGUAGE -> "Tracks General English comprehension, grammar precision, and written clarity.";
            case QUANTITATIVE_APTITUDE -> "Measures numerical accuracy, ratio/percentage fluency, and quantitative speed.";
            case MENTAL_ABILITY -> "Tracks logical puzzles, series completion, and analytical mental agility.";
            case CURRENT_AFFAIRS -> "Reflects awareness of national, state, governance, and policy developments.";
            case EXAM_ACCURACY -> "Measures precision in timed mock examinations and elimination of careless errors.";
            case EXAM_SPEED -> "Tracks question-solving pace under strict examination time constraints.";
            case STRENGTH, STAMINA, ENDURANCE, AGILITY, FLEXIBILITY, VITALITY, RECOVERY, PHYSICAL_CONSISTENCY, PHYSICAL_FITNESS ->
                    "Tracks verified home bodyweight training progression, physical resilience, and workout consistency.";
            case DISCIPLINE, CONSISTENCY, TIME_MANAGEMENT ->
                    "Measures adherence to daily schedules, streak maintenance, and reliable execution of planned blocks.";
            case COMMUNICATION -> "Tracks clarity of written notes, presentations, and structured verbal expression.";
            case CREATIVITY -> "Reflects original synthesis, project design, and innovative solution framing.";
            case FINANCIAL_KNOWLEDGE -> "Measures personal finance literacy, budgeting discipline, and economic understanding.";
            case EMOTIONAL_INTELLIGENCE -> "Tracks self-regulation, composure under pressure, and constructive interpersonal awareness.";
            case CAREER_READINESS -> "Reflects interview preparedness, portfolio quality, and professional career milestones.";
            case PROGRAMMING_SKILLS -> "Measures practical coding fluency, debugging rigor, and algorithmic implementation.";
            case CYBERSECURITY -> "Tracks security fundamentals, threat analysis, defensive architecture, and safe system practice.";
            case AI_AND_MACHINE_LEARNING -> "Measures understanding of ML fundamentals, LLM workflows, and applied AI engineering.";
            case FULL_STACK_DEVELOPMENT -> "Tracks end-to-end frontend, backend API, and database engineering proficiency.";
        };
    }

    public CharacterAttribute assessAttribute(String userId, Enums.AttributeKey key, RpgDtos.AttributeAssessmentRequest req) {
        CharacterAttribute attr = attributeRepository.findByUserIdAndAttributeKey(userId, key)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Attribute not found"));
        if (attr.isDeleted()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Deleted attribute must be restored before assessment.");
        }

        if (req.evidence().trim().length() < 8) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Concrete evidence is required to adjust an attribute");
        }

        Instant now = Instant.now();
        Integer previous = attr.getCurrentScore();

        CharacterAttribute.AttributeDelta delta = new CharacterAttribute.AttributeDelta();
        delta.setFromScore(previous);
        delta.setToScore(req.score());
        delta.setReason(req.reason() != null && !req.reason().isBlank() ? req.reason().trim() : "Verified assessment update");
        delta.setEvidence(req.evidence().trim());
        delta.setMethod(req.assessmentMethod().trim());
        delta.setAssessedAt(now);

        attr.setPreviousScore(previous);
        attr.setCurrentScore(req.score());
        attr.setStatus(req.assessmentMethod().equalsIgnoreCase("ESTIMATED")
                ? Enums.AttributeStatus.ESTIMATED
                : Enums.AttributeStatus.VERIFIED);
        attr.getEvidence().add(req.evidence().trim());
        attr.setAssessmentDate(now);
        attr.setAssessmentMethod(req.assessmentMethod().trim());
        attr.getImprovementHistory().add(delta);
        attr.setPendingAiRecommendation(null);

        if (req.score() < 50) {
            attr.setCurrentWeakness("Needs structured practice & verified milestones");
        } else if (req.score() < 75) {
            attr.setCurrentWeakness("Intermediate baseline — deepen applied mastery");
        } else {
            attr.setCurrentWeakness("Maintain edge with hard practical challenges");
        }

        if (req.nextMilestone() != null && !req.nextMilestone().isBlank()) {
            attr.setNextMilestone(req.nextMilestone().trim());
        } else {
            attr.setNextMilestone("Reach " + Math.min(100, req.score() + 10) + "/100 with verified project or exam evidence");
        }

        CharacterAttribute saved = attributeRepository.save(attr);

        PlayerProfile profile = profileRepository.findByUserId(userId).orElse(null);
        if (profile != null) {
            playerProfileService.refreshHonestAssessmentSummary(userId, profile);
            profileRepository.save(profile);
        }

        auditLogService.record(userId, "ATTRIBUTE_UPDATED", "attributes", saved.getId(),
                key.name() + " updated from " + previous + " to " + req.score() + " via " + req.assessmentMethod());
        return saved;
    }

    public CharacterAttribute proposeAiRecommendation(String userId, Enums.AttributeKey key,
                                                      int recommendedScore, String reason, String requiredEvidence) {
        CharacterAttribute attr = attributeRepository.findByUserIdAndAttributeKey(userId, key)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Attribute not found"));

        CharacterAttribute.PendingAiRecommendation rec = new CharacterAttribute.PendingAiRecommendation();
        rec.setRecommendedScore(Math.max(0, Math.min(100, recommendedScore)));
        rec.setReason(reason);
        rec.setRequiredEvidence(requiredEvidence);
        rec.setProposedAt(Instant.now());
        attr.setPendingAiRecommendation(rec);
        return attributeRepository.save(attr);
    }

    public CharacterAttribute approveAiRecommendation(String userId, Enums.AttributeKey key, RpgDtos.ApproveAiAttributeRequest req) {
        CharacterAttribute attr = attributeRepository.findByUserIdAndAttributeKey(userId, key)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Attribute not found"));

        if (attr.getPendingAiRecommendation() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "No pending AI recommendation exists for this attribute");
        }

        int recommended = attr.getPendingAiRecommendation().getRecommendedScore();
        RpgDtos.AttributeAssessmentRequest assessment = new RpgDtos.AttributeAssessmentRequest(
                recommended,
                "AI_RECOMMENDED_APPROVED",
                req.evidence(),
                attr.getPendingAiRecommendation().getReason(),
                null
        );
        return assessAttribute(userId, key, assessment);
    }
}
