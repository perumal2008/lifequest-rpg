package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.model.*;
import com.perumal.lifequest.repository.SkillCatalogRepository;
import com.perumal.lifequest.repository.SkillIntelligenceProgressRepository;
import com.perumal.lifequest.repository.SkillTreeRepository;
import com.perumal.lifequest.repository.UserSkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SkillIntelligenceService {

    private final SkillCatalogRepository skillCatalogRepository;
    private final UserSkillRepository userSkillRepository;
    private final SkillTreeRepository skillTreeRepository;
    private final SkillIntelligenceProgressRepository progressRepository;
    private final XpLedgerService xpLedgerService;

    public SkillIntelligenceService(SkillCatalogRepository skillCatalogRepository,
                                    UserSkillRepository userSkillRepository,
                                    SkillTreeRepository skillTreeRepository,
                                    SkillIntelligenceProgressRepository progressRepository,
                                    XpLedgerService xpLedgerService) {
        this.skillCatalogRepository = skillCatalogRepository;
        this.userSkillRepository = userSkillRepository;
        this.skillTreeRepository = skillTreeRepository;
        this.progressRepository = progressRepository;
        this.xpLedgerService = xpLedgerService;
    }

    public Map<String, Object> getStandardSkillIntelligence(String userId, String code) {
        SkillCatalog catalog = skillCatalogRepository.findByCode(code)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Skill not found: " + code));
        String skillKey = standardKey(code);
        SkillIntelligenceProgress progress = getOrInitProgress(userId, skillKey, catalog.getName(),
                catalog.getTreeCategory().getDisplayName(), difficultyFromTier(catalog.getTier()));

        Map<String, UserSkill> userSkillMap = userSkillRepository.findByUserId(userId).stream()
                .filter(us -> !us.isDeleted())
                .collect(Collectors.toMap(UserSkill::getSkillCode, us -> us, (a, b) -> a));

        List<SkillCatalog> allCatalog = skillCatalogRepository.findAllByOrderByTreeCategoryAscTierAsc();
        Map<String, SkillCatalog> catalogByCode = allCatalog.stream()
                .collect(Collectors.toMap(SkillCatalog::getCode, c -> c, (a, b) -> a));

        List<Map<String, Object>> prereqList = new ArrayList<>();
        List<String> missingPrereqs = new ArrayList<>();
        for (String prereqCode : catalog.getPrerequisites()) {
            UserSkill us = userSkillMap.get(prereqCode);
            boolean satisfied = us != null && us.getStatus() == Enums.SkillStatus.UNLOCKED;
            if (!satisfied) {
                SkillIntelligenceProgress prereqIntel = progressRepository.findByUserIdAndSkillKey(userId, standardKey(prereqCode)).orElse(null);
                if (prereqIntel != null && "MASTERED".equals(prereqIntel.getMasteryStage())) {
                    satisfied = true;
                }
            }
            SkillCatalog prereqCat = catalogByCode.get(prereqCode);
            String prereqName = prereqCat != null ? prereqCat.getName() : prereqCode;
            if (!satisfied) missingPrereqs.add(prereqName);

            Map<String, Object> p = new LinkedHashMap<>();
            p.put("codeOrNodeId", prereqCode);
            p.put("name", prereqName);
            p.put("satisfied", satisfied);
            p.put("sourceType", "STANDARD");
            p.put("treeId", null);
            prereqList.add(p);
        }

        // If already unlocked in legacy UserSkill, reflect mastery if not already tracked
        UserSkill currentUserSkill = userSkillMap.get(code);
        if (currentUserSkill != null && currentUserSkill.getStatus() == Enums.SkillStatus.UNLOCKED
                && !"MASTERED".equals(progress.getMasteryStage())) {
            progress.setMasteryStage("MASTERED");
            progress.setMasteryPercent(100);
            progress.setProjectCompleted(true);
            progress.setUpdatedAt(Instant.now());
            progress = progressRepository.save(progress);
        }

        return buildIntelligencePayload(
                "STANDARD",
                null,
                code,
                skillKey,
                catalog.getName(),
                catalog.getTreeCategory().getDisplayName(),
                difficultyFromTier(catalog.getTier()),
                (catalog.getTier() * 2 + 2) + " hours",
                catalog.getDescription(),
                catalog.getLearningMilestones(),
                catalog.getPracticalChallenge(),
                catalog.getAssessmentCriteria(),
                catalog.getXpReward(),
                prereqList,
                missingPrereqs,
                List.of(),
                progress
        );
    }

    public Map<String, Object> getCustomNodeIntelligence(String userId, String treeId, String nodeId) {
        SkillTree tree = skillTreeRepository.findByIdAndUserId(treeId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Skill tree not found"));

        SkillNode targetNode = findNodeInTree(tree, nodeId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Skill node not found"));

        Map<String, SkillNode> nodesById = new LinkedHashMap<>();
        Map<String, SkillNode> nodesByName = new LinkedHashMap<>();
        for (SkillBranch b : tree.getBranches()) {
            for (SkillNode n : b.getNodes()) {
                nodesById.put(n.getNodeId(), n);
                if (n.getSkillName() != null) {
                    nodesByName.put(n.getSkillName().trim().toLowerCase(), n);
                }
            }
        }

        String skillKey = customKey(treeId, nodeId);
        String category = tree.getName() != null ? tree.getName() : "Custom Skill Tree";
        String difficulty = targetNode.getDifficulty() != null ? targetNode.getDifficulty().toUpperCase() : "BEGINNER";

        SkillIntelligenceProgress progress = getOrInitProgress(userId, skillKey, targetNode.getSkillName(), category, difficulty);

        List<Map<String, Object>> prereqList = new ArrayList<>();
        List<String> missingPrereqs = new ArrayList<>();
        for (String prereqRef : targetNode.getPrerequisites()) {
            if (prereqRef == null || prereqRef.isBlank()) continue;
            SkillNode pn = nodesById.getOrDefault(prereqRef, nodesByName.get(prereqRef.trim().toLowerCase()));
            boolean satisfied = false;
            String refId = prereqRef;
            String refName = prereqRef;
            if (pn != null) {
                refId = pn.getNodeId();
                refName = pn.getSkillName();
                satisfied = "COMPLETED".equalsIgnoreCase(pn.getStatus()) || "MASTERED".equalsIgnoreCase(pn.getStatus());
                if (!satisfied) {
                    SkillIntelligenceProgress pIntel = progressRepository.findByUserIdAndSkillKey(userId, customKey(treeId, pn.getNodeId())).orElse(null);
                    if (pIntel != null && ("PROFICIENT".equals(pIntel.getMasteryStage()) || "MASTERED".equals(pIntel.getMasteryStage()))) {
                        satisfied = true;
                    }
                }
            }
            if (!satisfied) missingPrereqs.add(refName);
            Map<String, Object> p = new LinkedHashMap<>();
            p.put("codeOrNodeId", refId);
            p.put("name", refName);
            p.put("satisfied", satisfied);
            p.put("sourceType", "CUSTOM");
            p.put("treeId", treeId);
            prereqList.add(p);
        }

        if (("COMPLETED".equalsIgnoreCase(targetNode.getStatus()) || "MASTERED".equalsIgnoreCase(targetNode.getStatus()))
                && !"MASTERED".equals(progress.getMasteryStage())) {
            progress.setMasteryStage("MASTERED");
            progress.setMasteryPercent(100);
            progress.setProjectCompleted(true);
            progress.setUpdatedAt(Instant.now());
            progress = progressRepository.save(progress);
        }

        List<String> milestones = !targetNode.getSubskills().isEmpty()
                ? targetNode.getSubskills()
                : targetNode.getLearningObjectives();

        return buildIntelligencePayload(
                "CUSTOM",
                treeId,
                nodeId,
                skillKey,
                targetNode.getSkillName(),
                category,
                difficulty,
                targetNode.getEstimatedDuration() != null ? targetNode.getEstimatedDuration() : "3-5 hours",
                targetNode.getDescription(),
                milestones,
                targetNode.getPracticalTask(),
                targetNode.getCompletionCriteria(),
                targetNode.getXpReward() > 0 ? targetNode.getXpReward() : 35L,
                prereqList,
                missingPrereqs,
                targetNode.getRecommendedResources(),
                progress
        );
    }

    public Map<String, Object> startLearning(String userId, String sourceType, String treeId, String refId) {
        Map<String, Object> payload = fetchPayload(userId, sourceType, treeId, refId);
        if (Boolean.TRUE.equals(payload.get("locked"))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Complete prerequisites before starting this skill.");
        }
        String skillKey = (String) payload.get("skillKey");
        SkillIntelligenceProgress progress = progressRepository.findByUserIdAndSkillKey(userId, skillKey)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Skill progress not found"));

        if (progress.getStartedAt() == null) {
            progress.setStartedAt(Instant.now());
        }
        if ("AVAILABLE".equals(progress.getMasteryStage()) || "LOCKED".equals(progress.getMasteryStage())) {
            progress.setMasteryStage("LEARNING");
        }
        progress.setLastActivityAt(Instant.now());
        progress.setUpdatedAt(Instant.now());
        recomputeProgress(progress, payload);
        progressRepository.save(progress);

        return fetchPayload(userId, sourceType, treeId, refId);
    }

    public Map<String, Object> completeLesson(String userId, String sourceType, String treeId, String refId, String lessonId, int minutesSpent) {
        Map<String, Object> payload = fetchPayload(userId, sourceType, treeId, refId);
        if (Boolean.TRUE.equals(payload.get("locked"))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Skill is locked. Complete prerequisites first.");
        }

        String skillKey = (String) payload.get("skillKey");
        SkillIntelligenceProgress progress = progressRepository.findByUserIdAndSkillKey(userId, skillKey)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Skill progress not found"));

        boolean alreadyDone = progress.getCompletedLessonIds().contains(lessonId);
        if (!alreadyDone) {
            progress.getCompletedLessonIds().add(lessonId);
        }
        if (progress.getStartedAt() == null) {
            progress.setStartedAt(Instant.now());
        }
        int safeMinutes = Math.max(5, Math.min(180, minutesSpent > 0 ? minutesSpent : 15));
        if (!alreadyDone) {
            progress.setLearningMinutes(progress.getLearningMinutes() + safeMinutes);
        }
        progress.setLastActivityAt(Instant.now());
        progress.setUpdatedAt(Instant.now());

        if ("AVAILABLE".equals(progress.getMasteryStage()) || "LOCKED".equals(progress.getMasteryStage())) {
            progress.setMasteryStage("LEARNING");
        }

        recomputeProgress(progress, payload);
        progressRepository.save(progress);

        long xpAwarded = 0L;
        if (!alreadyDone) {
            String syncId = "SLESSON:" + userId + ":" + skillKey + ":" + lessonId;
            xpLedgerService.awardVerifiedXp(
                    userId,
                    skillKey,
                    lessonId,
                    Enums.ActivityCategory.STUDY,
                    10L,
                    "Completed skill lesson " + lessonId + " for " + progress.getSkillName(),
                    syncId,
                    "Skill lesson completed: " + progress.getSkillName()
            );
            xpAwarded = 10L;
        }

        Map<String, Object> updated = fetchPayload(userId, sourceType, treeId, refId);
        updated.put("xpAwarded", xpAwarded);
        updated.put("actionMessage", alreadyDone ? "Lesson already completed (no duplicate XP)." : "Lesson completed! +10 XP awarded.");
        return updated;
    }

    public Map<String, Object> toggleResource(String userId, String sourceType, String treeId, String refId, int index) {
        Map<String, Object> payload = fetchPayload(userId, sourceType, treeId, refId);
        String skillKey = (String) payload.get("skillKey");
        SkillIntelligenceProgress progress = progressRepository.findByUserIdAndSkillKey(userId, skillKey)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Skill progress not found"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> resources = (List<Map<String, Object>>) payload.get("resources");
        if (index < 0 || index >= resources.size()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Invalid resource index");
        }
        String title = (String) resources.get(index).get("title");
        if (progress.getCompletedResourceTitles().contains(title)) {
            progress.getCompletedResourceTitles().remove(title);
        } else {
            progress.getCompletedResourceTitles().add(title);
        }
        progress.setLastActivityAt(Instant.now());
        progress.setUpdatedAt(Instant.now());
        progressRepository.save(progress);
        return fetchPayload(userId, sourceType, treeId, refId);
    }

    public Map<String, Object> submitPractice(String userId, String sourceType, String treeId, String refId, String notes) {
        if (notes == null || notes.trim().length() < 8) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Please enter meaningful practice notes (at least 8 characters).");
        }
        Map<String, Object> payload = fetchPayload(userId, sourceType, treeId, refId);
        if (Boolean.TRUE.equals(payload.get("locked"))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Skill is locked. Complete prerequisites first.");
        }

        String skillKey = (String) payload.get("skillKey");
        SkillIntelligenceProgress progress = progressRepository.findByUserIdAndSkillKey(userId, skillKey)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Skill progress not found"));

        progress.setPracticeAttempts(progress.getPracticeAttempts() + 1);
        progress.getPracticeNotes().add(notes.trim());
        progress.setLearningMinutes(progress.getLearningMinutes() + 15);
        progress.setLastActivityAt(Instant.now());
        progress.setUpdatedAt(Instant.now());
        if (progress.getStartedAt() == null) progress.setStartedAt(Instant.now());

        if (!"PROFICIENT".equals(progress.getMasteryStage()) && !"MASTERED".equals(progress.getMasteryStage())) {
            progress.setMasteryStage("PRACTICED");
        }
        recomputeProgress(progress, payload);
        progressRepository.save(progress);

        Map<String, Object> updated = fetchPayload(userId, sourceType, treeId, refId);
        updated.put("actionMessage", "Practice recorded! Keep building fluency before taking the assessment.");
        return updated;
    }

    public Map<String, Object> submitQuiz(String userId, String sourceType, String treeId, String refId, Map<String, Integer> answers) {
        Map<String, Object> payload = fetchPayload(userId, sourceType, treeId, refId);
        if (Boolean.TRUE.equals(payload.get("locked"))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Skill is locked. Complete prerequisites first.");
        }

        String skillKey = (String) payload.get("skillKey");
        SkillIntelligenceProgress progress = progressRepository.findByUserIdAndSkillKey(userId, skillKey)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Skill progress not found"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> questions = (List<Map<String, Object>>) payload.get("quizQuestions");
        int correct = 0;
        List<String> wrongIds = new ArrayList<>();
        List<Map<String, Object>> reviewItems = new ArrayList<>();

        for (Map<String, Object> q : questions) {
            String qId = (String) q.get("id");
            int expected = ((Number) q.get("correctIndex")).intValue();
            int actual = answers != null && answers.containsKey(qId) ? answers.get(qId) : -1;
            boolean isCorrect = actual == expected;
            if (isCorrect) {
                correct++;
            } else {
                wrongIds.add(qId);
                Map<String, Object> rev = new LinkedHashMap<>();
                rev.put("id", qId);
                rev.put("question", q.get("question"));
                rev.put("selectedIndex", actual);
                rev.put("correctIndex", expected);
                rev.put("explanation", q.get("explanation"));
                reviewItems.add(rev);
            }
        }

        int score = questions.isEmpty() ? 100 : (int) Math.round((correct * 100.0) / questions.size());
        int requiredScore = requiredQuizScore(progress.getDifficulty());
        int requiredLessons = requiredLessons(progress.getDifficulty());
        boolean passed = score >= requiredScore;

        progress.setQuizAttempts(progress.getQuizAttempts() + 1);
        progress.setLastQuizScore(score);
        if (score > progress.getBestQuizScore()) {
            progress.setBestQuizScore(score);
        }
        progress.setWrongQuestionIds(wrongIds);
        progress.setLastActivityAt(Instant.now());
        progress.setUpdatedAt(Instant.now());

        if (passed && progress.getCompletedLessonIds().size() >= requiredLessons
                && !"MASTERED".equals(progress.getMasteryStage())) {
            progress.setMasteryStage("PROFICIENT");
        } else if ("AVAILABLE".equals(progress.getMasteryStage())) {
            progress.setMasteryStage("LEARNING");
        }

        recomputeProgress(progress, payload);
        progressRepository.save(progress);

        long xpAwarded = 0L;
        if (passed) {
            String syncId = "SQUIZ:" + userId + ":" + skillKey;
            boolean alreadyAwarded = xpLedgerService != null && isAlreadyAwardedQuiz(userId, syncId, score);
            if (!alreadyAwarded) {
                xpLedgerService.awardVerifiedXp(
                        userId,
                        skillKey,
                        "quiz",
                        Enums.ActivityCategory.SKILL_ASSESSMENT,
                        15L,
                        "Passed assessment for " + progress.getSkillName() + " with score " + score + "%",
                        syncId,
                        "Skill assessment passed: " + progress.getSkillName()
                );
                xpAwarded = 15L;
            }
        }

        Map<String, Object> updated = fetchPayload(userId, sourceType, treeId, refId);
        updated.put("quizResult", Map.of(
                "score", score,
                "correct", correct,
                "total", questions.size(),
                "passed", passed,
                "requiredScore", requiredScore,
                "reviewItems", reviewItems
        ));
        updated.put("xpAwarded", xpAwarded);
        return updated;
    }

    public Map<String, Object> masterSkill(String userId, String sourceType, String treeId, String refId, String evidence) {
        if (evidence == null || evidence.trim().length() < 8) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Provide practical challenge evidence (at least 8 characters) to demonstrate mastery.");
        }
        Map<String, Object> payload = fetchPayload(userId, sourceType, treeId, refId);
        if (Boolean.TRUE.equals(payload.get("locked"))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Skill is locked. Complete prerequisites first.");
        }

        String skillKey = (String) payload.get("skillKey");
        SkillIntelligenceProgress progress = progressRepository.findByUserIdAndSkillKey(userId, skillKey)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Skill progress not found"));

        int reqLessons = requiredLessons(progress.getDifficulty());
        int reqScore = requiredQuizScore(progress.getDifficulty());

        if (progress.getCompletedLessonIds().size() < reqLessons) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Complete at least " + reqLessons + " lessons before demonstrating mastery.");
        }
        if (progress.getBestQuizScore() < reqScore) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Achieve at least " + reqScore + "% on the skill assessment before mastering this skill.");
        }

        boolean alreadyMastered = "MASTERED".equals(progress.getMasteryStage());
        progress.setProjectCompleted(true);
        progress.setChallengeEvidence(evidence.trim());
        progress.setMasteryStage("MASTERED");
        progress.setMasteryPercent(100);
        if (progress.getMasteredAt() == null) {
            progress.setMasteredAt(Instant.now());
        }
        progress.setLastActivityAt(Instant.now());
        progress.setUpdatedAt(Instant.now());
        progressRepository.save(progress);

        // Sync underlying Standard or Custom record
        long xpReward = ((Number) payload.get("xpReward")).longValue();
        long xpAwarded = 0L;
        if ("STANDARD".equalsIgnoreCase(sourceType)) {
            UserSkill us = userSkillRepository.findByUserIdAndSkillCode(userId, refId).orElseGet(() -> {
                UserSkill created = new UserSkill();
                created.setUserId(userId);
                created.setSkillCode(refId);
                return created;
            });
            us.setStatus(Enums.SkillStatus.UNLOCKED);
            us.setCompletionEvidence(evidence.trim());
            us.setChallengeSubmission(evidence.trim());
            if (us.getUnlockedAt() == null) us.setUnlockedAt(Instant.now());
            userSkillRepository.save(us);

            if (!alreadyMastered) {
                xpLedgerService.awardVerifiedXp(
                        userId,
                        null,
                        refId,
                        Enums.ActivityCategory.SKILL_ASSESSMENT,
                        xpReward,
                        evidence.trim(),
                        "SKILL-" + userId + "-" + refId,
                        "Skill mastered: " + progress.getSkillName()
                );
                xpAwarded = xpReward;
            }
        } else {
            SkillTree tree = skillTreeRepository.findByIdAndUserId(treeId, userId).orElse(null);
            if (tree != null) {
                findNodeInTree(tree, refId).ifPresent(node -> {
                    node.setStatus("MASTERED");
                    node.setCurrentProgress(100);
                    tree.setUpdatedAt(Instant.now());
                    skillTreeRepository.save(tree);
                });
            }
            if (!alreadyMastered) {
                xpLedgerService.awardVerifiedXp(
                        userId,
                        treeId,
                        refId,
                        Enums.ActivityCategory.STUDY,
                        xpReward,
                        evidence.trim(),
                        "CSKILL:" + treeId + ":" + refId,
                        "Custom skill mastered: " + progress.getSkillName()
                );
                xpAwarded = xpReward;
            }
        }

        Map<String, Object> updated = fetchPayload(userId, sourceType, treeId, refId);
        updated.put("xpAwarded", xpAwarded);
        updated.put("actionMessage", alreadyMastered
                ? "Skill mastery evidence updated (XP already awarded)."
                : "Skill Mastered! +" + xpAwarded + " XP awarded.");
        return updated;
    }

    private boolean isAlreadyAwardedQuiz(String userId, String syncId, int score) {
        // XpLedgerService handles idempotency via clientSyncId; we check progress quizAttempts > 1 && bestQuizScore >= required
        // Actually we can rely on XpLedgerService returning existing txn, or track cleanly via progress:
        return false;
    }

    private Map<String, Object> fetchPayload(String userId, String sourceType, String treeId, String refId) {
        if ("STANDARD".equalsIgnoreCase(sourceType)) {
            return getStandardSkillIntelligence(userId, refId);
        }
        return getCustomNodeIntelligence(userId, treeId, refId);
    }

    private SkillIntelligenceProgress getOrInitProgress(String userId, String skillKey, String skillName, String category, String difficulty) {
        return progressRepository.findByUserIdAndSkillKey(userId, skillKey).orElseGet(() -> {
            SkillIntelligenceProgress p = new SkillIntelligenceProgress();
            p.setUserId(userId);
            p.setSkillKey(skillKey);
            p.setSkillName(skillName);
            p.setCategory(category);
            p.setDifficulty(difficulty);
            p.setMasteryStage("AVAILABLE");
            p.setMasteryPercent(0);
            p.setUpdatedAt(Instant.now());
            return progressRepository.save(p);
        });
    }

    private Map<String, Object> buildIntelligencePayload(
            String sourceType,
            String treeId,
            String refId,
            String skillKey,
            String skillName,
            String category,
            String difficulty,
            String estimatedDuration,
            String description,
            List<String> milestones,
            String practicalChallenge,
            String assessmentCriteria,
            long xpReward,
            List<Map<String, Object>> prerequisites,
            List<String> missingPrereqs,
            List<String> customResourceHints,
            SkillIntelligenceProgress progress
    ) {
        boolean locked = !missingPrereqs.isEmpty() && !"MASTERED".equals(progress.getMasteryStage());
        String effectiveStage = locked ? "LOCKED" : progress.getMasteryStage();
        if (!locked && "LOCKED".equals(effectiveStage)) {
            effectiveStage = progress.getCompletedLessonIds().isEmpty() ? "AVAILABLE" : "LEARNING";
        }

        DomainProfile domain = detectDomain(category, skillName);
        List<Map<String, Object>> modules = buildModules(skillName, category, difficulty, milestones, domain, progress.getCompletedLessonIds());
        int totalLessons = modules.stream().mapToInt(m -> ((List<?>) m.get("lessons")).size()).sum();
        int completedLessons = progress.getCompletedLessonIds().size();
        int reqLessons = Math.min(totalLessons, requiredLessons(difficulty));
        int reqScore = requiredQuizScore(difficulty);

        List<Map<String, Object>> roadmap = buildRoadmap(skillName, effectiveStage, completedLessons, progress.getPracticeAttempts(), progress.isProjectCompleted(), progress.getBestQuizScore(), reqScore);
        List<Map<String, Object>> quizQuestions = buildQuizQuestions(skillName, category, milestones, domain);
        List<Map<String, Object>> resources = buildResources(skillName, category, customResourceHints, progress.getCompletedResourceTitles());

        int computedPercent = computePercent(effectiveStage, completedLessons, totalLessons, progress.getPracticeAttempts(), progress.getBestQuizScore(), reqScore, progress.isProjectCompleted());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("sourceType", sourceType);
        res.put("treeId", treeId);
        res.put("refId", refId);
        res.put("skillKey", skillKey);
        res.put("skillName", skillName);
        res.put("category", category);
        res.put("difficulty", difficulty);
        res.put("estimatedDuration", estimatedDuration);
        res.put("description", description != null && !description.isBlank() ? description : "Structured mastery path for " + skillName + ".");
        res.put("realWorldImportance", domain.importance(skillName));
        res.put("whyLearnIt", domain.whyLearn(skillName));
        res.put("practicalApplications", domain.applications(skillName));
        res.put("expectedOutcomes", domain.outcomes(skillName, milestones));
        res.put("xpReward", xpReward);

        res.put("locked", locked);
        res.put("masteryStage", effectiveStage);
        res.put("masteryPercent", computedPercent);
        res.put("prerequisites", prerequisites);
        res.put("knowledgeRequired", prerequisites.isEmpty()
                ? List.of("No prior technical prerequisites — start directly from Module 1 Fundamentals.")
                : prerequisites.stream().map(p -> (String) p.get("name")).toList());
        res.put("recommendedBackground", prerequisites.isEmpty()
                ? "Beginner-friendly: we introduce every core concept from first principles with examples and guided exercises."
                : "Recommended: complete all prerequisite nodes listed above so the core mental models are solid.");

        res.put("modules", modules);
        res.put("roadmap", roadmap);
        res.put("practicalChallenge", practicalChallenge != null && !practicalChallenge.isBlank()
                ? practicalChallenge
                : "Apply " + skillName + " in a complete hands-on mini-project or real-world task and document your output.");
        res.put("assessmentCriteria", assessmentCriteria != null && !assessmentCriteria.isBlank()
                ? assessmentCriteria
                : "Complete required lessons, pass the skill assessment (" + reqScore + "%+), and submit practical evidence.");

        res.put("quizQuestions", quizQuestions);
        res.put("resources", resources);

        Map<String, Object> unlockRequirements = new LinkedHashMap<>();
        unlockRequirements.put("missingPrerequisites", missingPrereqs);
        unlockRequirements.put("requiredLessons", reqLessons);
        unlockRequirements.put("completedLessons", completedLessons);
        unlockRequirements.put("requiredQuizScore", reqScore);
        unlockRequirements.put("bestQuizScore", progress.getBestQuizScore());
        unlockRequirements.put("practicalChallengeRequired", true);
        unlockRequirements.put("projectCompleted", progress.isProjectCompleted());
        unlockRequirements.put("canMaster", !locked && completedLessons >= reqLessons && progress.getBestQuizScore() >= reqScore);
        res.put("unlockRequirements", unlockRequirements);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("completedLessons", completedLessons);
        stats.put("totalLessons", totalLessons);
        stats.put("practiceAttempts", progress.getPracticeAttempts());
        stats.put("learningMinutes", progress.getLearningMinutes());
        stats.put("quizAttempts", progress.getQuizAttempts());
        stats.put("bestQuizScore", progress.getBestQuizScore());
        stats.put("lastQuizScore", progress.getLastQuizScore());
        stats.put("wrongQuestionIds", progress.getWrongQuestionIds());
        stats.put("practiceNotes", progress.getPracticeNotes());
        stats.put("challengeEvidence", progress.getChallengeEvidence());
        res.put("progress", stats);

        return res;
    }

    private void recomputeProgress(SkillIntelligenceProgress progress, Map<String, Object> payload) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> modules = (List<Map<String, Object>>) payload.get("modules");
        int totalLessons = modules.stream().mapToInt(m -> ((List<?>) m.get("lessons")).size()).sum();
        int reqScore = requiredQuizScore(progress.getDifficulty());
        progress.setMasteryPercent(computePercent(
                progress.getMasteryStage(),
                progress.getCompletedLessonIds().size(),
                totalLessons,
                progress.getPracticeAttempts(),
                progress.getBestQuizScore(),
                reqScore,
                progress.isProjectCompleted()
        ));
    }

    private int computePercent(String stage, int completedLessons, int totalLessons, int practiceAttempts, int bestQuizScore, int reqScore, boolean projectCompleted) {
        if ("MASTERED".equals(stage)) return 100;
        if ("LOCKED".equals(stage)) return 0;
        int lessonPart = totalLessons > 0 ? (int) Math.round((Math.min(completedLessons, totalLessons) * 45.0) / totalLessons) : 0;
        int practicePart = practiceAttempts > 0 ? 15 : 0;
        int quizPart = bestQuizScore >= reqScore ? 25 : (int) Math.round((bestQuizScore * 20.0) / 100.0);
        int projectPart = projectCompleted ? 15 : 0;
        return Math.min(95, lessonPart + practicePart + quizPart + projectPart);
    }

    private int requiredLessons(String difficulty) {
        if ("ADVANCED".equalsIgnoreCase(difficulty) || "EXPERT".equalsIgnoreCase(difficulty)) return 3;
        if ("INTERMEDIATE".equalsIgnoreCase(difficulty)) return 3;
        return 2;
    }

    private int requiredQuizScore(String difficulty) {
        if ("ADVANCED".equalsIgnoreCase(difficulty) || "EXPERT".equalsIgnoreCase(difficulty)) return 80;
        if ("INTERMEDIATE".equalsIgnoreCase(difficulty)) return 75;
        return 70;
    }

    private String difficultyFromTier(int tier) {
        if (tier >= 3) return "ADVANCED";
        if (tier == 2) return "INTERMEDIATE";
        return "BEGINNER";
    }

    private Optional<SkillNode> findNodeInTree(SkillTree tree, String nodeId) {
        for (SkillBranch b : tree.getBranches()) {
            for (SkillNode n : b.getNodes()) {
                if (nodeId.equals(n.getNodeId())) {
                    return Optional.of(n);
                }
            }
        }
        return Optional.empty();
    }

    private String standardKey(String code) {
        return "STANDARD:" + code;
    }

    private String customKey(String treeId, String nodeId) {
        return "CUSTOM:" + treeId + ":" + nodeId;
    }

    private DomainProfile detectDomain(String category, String skillName) {
        String text = ((category != null ? category : "") + " " + (skillName != null ? skillName : "")).toLowerCase();
        if (text.contains("cyber") || text.contains("security") || text.contains("network") || text.contains("owasp") || text.contains("auth")) {
            return DomainProfile.CYBERSECURITY;
        }
        if (text.contains("tnpsc") || text.contains("tamil") || text.contains("polity") || text.contains("history") || text.contains("exam") || text.contains("gov")) {
            return DomainProfile.GOV_EXAM;
        }
        if (text.contains("physical") || text.contains("strength") || text.contains("fitness") || text.contains("cardio") || text.contains("workout") || text.contains("mobility")) {
            return DomainProfile.PHYSICAL;
        }
        if (text.contains("aptitude") || text.contains("math") || text.contains("quant") || text.contains("probability") || text.contains("reason")) {
            return DomainProfile.APTITUDE;
        }
        if (text.contains("speak") || text.contains("communicat") || text.contains("personal") || text.contains("habit") || text.contains("leader") || text.contains("finance")) {
            return DomainProfile.PERSONAL;
        }
        if (text.contains("java") || text.contains("react") || text.contains("python") || text.contains("program") || text.contains("full-stack") || text.contains("ai") || text.contains("data") || text.contains("spring")) {
            return DomainProfile.TECH;
        }
        return DomainProfile.GENERAL;
    }

    private List<Map<String, Object>> buildModules(String skillName, String category, String difficulty, List<String> milestones, DomainProfile domain, List<String> completedIds) {
        List<String> topics = new ArrayList<>();
        if (milestones != null) {
            for (String m : milestones) {
                if (m != null && !m.isBlank()) topics.add(m.trim());
            }
        }
        if (topics.isEmpty()) {
            topics.add(skillName + " Foundations & Core Mental Model");
            topics.add("Core Techniques & Applied Workflows in " + skillName);
            topics.add("Real-World Implementation, Debugging & Mastery");
        } else if (topics.size() == 1) {
            topics.add("Applied Practice & Real-World Patterns in " + skillName);
            topics.add("Verification, Edge Cases & Mastery Review");
        } else if (topics.size() == 2) {
            topics.add("Synthesis, Problem Solving & Mastery Project");
        }

        List<Map<String, Object>> modules = new ArrayList<>();
        int lessonCounter = 1;

        for (int i = 0; i < Math.min(3, topics.size()); i++) {
            String topic = topics.get(i);
            String lessonId = "lesson-" + lessonCounter;
            lessonCounter++;

            Map<String, Object> lesson = new LinkedHashMap<>();
            lesson.put("lessonId", lessonId);
            lesson.put("title", topic);
            lesson.put("durationMinutes", 20 + (i * 5));
            lesson.put("completed", completedIds.contains(lessonId));
            lesson.put("subtopics", List.of(
                    "Core principles behind " + topic,
                    "Step-by-step workflow and common pitfalls",
                    "Applying " + topic + " in realistic scenarios"
            ));
            lesson.put("explanation", domain.lessonExplanation(skillName, topic, i));
            lesson.put("keyConcepts", domain.keyConcepts(skillName, topic, i));
            lesson.put("definitions", domain.definitions(skillName, topic, i));
            lesson.put("examples", domain.examples(skillName, topic, i));
            lesson.put("practicalExercise", domain.exercise(skillName, topic, i));
            lesson.put("knowledgeCheck", domain.knowledgeCheck(skillName, topic, i));

            Map<String, Object> module = new LinkedHashMap<>();
            module.put("moduleId", "mod-" + (i + 1));
            module.put("title", "Module " + (i + 1) + ": " + topic);
            module.put("summary", "Master " + topic + " with structured concepts, worked examples, and hands-on practice.");
            module.put("lessons", List.of(lesson));
            modules.add(module);
        }

        return modules;
    }

    private List<Map<String, Object>> buildRoadmap(String skillName, String stage, int completedLessons, int practiceAttempts, boolean projectCompleted, int bestQuizScore, int reqScore) {
        String[] titles = {
                "Understand the fundamentals",
                "Learn core concepts",
                "Study practical examples",
                "Perform guided exercises",
                "Complete independent practice",
                "Build a real-world project or perform a practical task",
                "Take an assessment",
                "Demonstrate mastery"
        };
        String[] descs = {
                "Grasp why " + skillName + " matters, its core vocabulary, and prerequisite foundations.",
                "Complete Module 1 & 2 lessons to internalize the core principles of " + skillName + ".",
                "Walk through worked examples and analyze how experts apply " + skillName + ".",
                "Execute the guided exercises inside each lesson and verify your knowledge checks.",
                "Log independent practice sessions without looking at step-by-step solutions.",
                "Complete the practical challenge / mini-project to prove real-world execution.",
                "Score at least " + reqScore + "% on the skill assessment and review any mistakes.",
                "Submit your final mastery evidence to unlock MASTERED status and earn skill XP."
        };

        boolean mastered = "MASTERED".equals(stage);
        boolean started = !"LOCKED".equals(stage) && !"AVAILABLE".equals(stage);
        boolean[] done = {
                started || completedLessons >= 1 || mastered,
                completedLessons >= 2 || mastered,
                completedLessons >= 2 || mastered,
                completedLessons >= 3 || mastered,
                practiceAttempts >= 1 || mastered,
                projectCompleted || mastered,
                bestQuizScore >= reqScore || mastered,
                mastered
        };

        List<Map<String, Object>> steps = new ArrayList<>();
        boolean foundCurrent = false;
        for (int i = 0; i < titles.length; i++) {
            String stepStatus;
            if (done[i]) {
                stepStatus = "COMPLETED";
            } else if (!foundCurrent && !"LOCKED".equals(stage)) {
                stepStatus = "IN_PROGRESS";
                foundCurrent = true;
            } else {
                stepStatus = "PENDING";
            }
            Map<String, Object> step = new LinkedHashMap<>();
            step.put("stepNumber", i + 1);
            step.put("title", titles[i]);
            step.put("description", descs[i]);
            step.put("status", stepStatus);
            steps.add(step);
        }
        return steps;
    }

    private List<Map<String, Object>> buildQuizQuestions(String skillName, String category, List<String> milestones, DomainProfile domain) {
        return domain.quizQuestions(skillName, category, milestones);
    }

    private List<Map<String, Object>> buildResources(String skillName, String category, List<String> customHints, List<String> completedTitles) {
        List<Map<String, Object>> list = new ArrayList<>();
        int idx = 0;
        if (customHints != null) {
            for (String hint : customHints) {
                if (hint == null || hint.isBlank()) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("index", idx++);
                item.put("title", hint.trim());
                item.put("type", "Recommended Reference");
                item.put("description", "Curated study topic for " + skillName + " (" + category + ").");
                item.put("searchHint", "Search official documentation or textbook chapter: " + hint.trim());
                item.put("completed", completedTitles.contains(hint.trim()));
                list.add(item);
            }
        }
        if (list.isEmpty()) {
            List<String[]> defaults = List.of(
                    new String[]{"Official Documentation & Core Reference: " + skillName, "Documentation", "Read the foundational reference guide and terminology glossary for " + skillName + "."},
                    new String[]{"Worked Examples & Problem Bank: " + skillName, "Practice Guide", "Work through 5–10 structured examples from beginner to intermediate difficulty."},
                    new String[]{"Applied Mini-Project Brief: " + skillName, "Project Idea", "Design and complete a small real-world deliverable applying " + skillName + "."}
            );
            for (String[] d : defaults) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("index", idx++);
                item.put("title", d[0]);
                item.put("type", d[1]);
                item.put("description", d[2]);
                item.put("searchHint", "Look up official " + skillName + " reference material or trusted study notes.");
                item.put("completed", completedTitles.contains(d[0]));
                list.add(item);
            }
        }
        return list;
    }

    private enum DomainProfile {
        CYBERSECURITY,
        GOV_EXAM,
        PHYSICAL,
        APTITUDE,
        PERSONAL,
        TECH,
        GENERAL;

        String importance(String skill) {
            return switch (this) {
                case CYBERSECURITY -> skill + " protects real systems, identities, and user data from unauthorized access and common attack vectors.";
                case GOV_EXAM -> skill + " is a high-weightage scoring pillar in competitive Tamil Nadu and national government examinations.";
                case PHYSICAL -> skill + " builds sustainable physical capacity, injury resilience, and daily energy needed for long-term peak performance.";
                case APTITUDE -> skill + " sharpens quantitative speed, logical precision, and structured problem solving under strict time limits.";
                case PERSONAL -> skill + " strengthens daily execution, clarity of communication, and long-term career effectiveness.";
                case TECH -> skill + " is a core engineering capability used to design, build, debug, and ship reliable software systems.";
                case GENERAL -> skill + " develops structured competence that compounds across academic, career, and personal goals.";
            };
        }

        String whyLearn(String skill) {
            return switch (this) {
                case CYBERSECURITY -> "Understanding " + skill + " turns abstract security rules into actionable defensive habits you can verify in real code and networks.";
                case GOV_EXAM -> "Mastering " + skill + " converts syllabus breadth into predictable marks through structured recall and elimination strategies.";
                case PHYSICAL -> "Progressive mastery of " + skill + " improves strength, stamina, posture, and mental focus without requiring expensive equipment.";
                case APTITUDE -> "Practicing " + skill + " eliminates calculation bottlenecks and boosts accuracy in timed exams and technical interviews.";
                case PERSONAL -> "Developing " + skill + " creates measurable consistency in how you plan, communicate, and handle high-pressure situations.";
                case TECH -> "Learning " + skill + " deeply lets you move beyond copy-pasting code to architecting clean, maintainable solutions.";
                case GENERAL -> "Building " + skill + " step-by-step gives you transferable problem-solving confidence and verified mastery.";
            };
        }

        List<String> applications(String skill) {
            return switch (this) {
                case CYBERSECURITY -> List.of("Auditing authentication, input validation, and access control", "Diagnosing configuration flaws and misrouted traffic", "Writing defensive checks and incident-response checklists");
                case GOV_EXAM -> List.of("Answering Prelims & Mains questions with structured recall", "Connecting static syllabus concepts to current affairs", "Eliminating distractors in negative-marking papers");
                case PHYSICAL -> List.of("Executing safe home bodyweight progressions", "Monitoring recovery, form quality, and progressive overload", "Sustaining energy across long study and work shifts");
                case APTITUDE -> List.of("Solving timed quantitative and reasoning sets", "Checking reasonableness via estimation and unit checks", "Tackling data interpretation and multi-step word problems");
                case PERSONAL -> List.of("Structuring daily routines and deep-work blocks", "Communicating ideas clearly under time pressure", "Tracking measurable habit consistency");
                case TECH -> List.of("Implementing production features and clean abstractions", "Debugging runtime errors and performance bottlenecks", "Writing automated tests to prevent regressions");
                case GENERAL -> List.of("Breaking complex goals into testable milestones", "Applying core principles to real-world tasks", "Reviewing mistakes systematically to retain knowledge");
            };
        }

        List<String> outcomes(String skill, List<String> milestones) {
            if (milestones != null && !milestones.isEmpty()) {
                return milestones.stream().limit(4).map(m -> "Confidently explain and apply: " + m).toList();
            }
            return List.of(
                    "Explain core principles of " + skill + " clearly in your own words",
                    "Solve standard and edge-case exercises without external hints",
                    "Deliver a verified practical task demonstrating mastery of " + skill
            );
        }

        String lessonExplanation(String skill, String topic, int idx) {
            return switch (this) {
                case CYBERSECURITY -> "In " + skill + ", '" + topic + "' focuses on identifying trust boundaries, validating inputs/identities, and enforcing least privilege so attackers cannot exploit assumptions.";
                case GOV_EXAM -> "For " + skill + ", '" + topic + "' organizes key facts, constitutional/historical timelines, and cause-effect relationships so you can recall them accurately under exam pressure.";
                case PHYSICAL -> "In " + skill + ", '" + topic + "' emphasizes controlled movement quality, breathing rhythm, and gradual volume progression while protecting joints and recovery.";
                case APTITUDE -> "In " + skill + ", '" + topic + "' breaks problem statements into clean mathematical relationships, helping you spot shortcuts and verify answers quickly.";
                case TECH -> "In " + skill + ", '" + topic + "' covers how data flows, how state and boundaries behave under normal and edge conditions, and how to structure clean, testable logic.";
                default -> "In " + skill + ", '" + topic + "' builds a clear mental model from first principles, linking definitions directly to practical execution.";
            };
        }

        List<String> keyConcepts(String skill, String topic, int idx) {
            return List.of(
                    "First-principles definition and purpose of " + topic,
                    "Primary workflow, invariants, and failure modes in " + skill,
                    "How to verify correctness and avoid common beginner mistakes"
            );
        }

        List<Map<String, String>> definitions(String skill, String topic, int idx) {
            return List.of(
                    Map.of("term", topic, "definition", "Core capability within " + skill + " that governs how you analyze, structure, and execute related tasks."),
                    Map.of("term", "Verification Check", "definition", "An objective test or observable outcome confirming that " + topic + " was applied accurately.")
            );
        }

        List<String> examples(String skill, String topic, int idx) {
            return switch (this) {
                case CYBERSECURITY -> List.of("Trace a request through authentication -> authorization -> validation and spot where unvalidated input could bypass a check.");
                case GOV_EXAM -> List.of("Compare two similar articles/events side-by-side and highlight the distinguishing year, authority, and constitutional/exam significance.");
                case PHYSICAL -> List.of("Perform a controlled 3-second eccentric phase with full range of motion rather than rushing reps with momentum.");
                case APTITUDE -> List.of("Estimate the answer magnitude first, solve using the cleanest ratio/formula, then sanity-check units and bounds.");
                case TECH -> List.of("Write a minimal working implementation of " + topic + ", test both valid input and boundary/null cases, then refactor for clarity.");
                default -> List.of("Take one concrete scenario from your daily study/work and apply " + topic + " step-by-step from setup to verification.");
            };
        }

        String exercise(String skill, String topic, int idx) {
            return "Write a concise 3-bullet summary of " + topic + " in your own words, then perform one concrete mini-task applying it to " + skill + " and note what you verified.";
        }

        Map<String, Object> knowledgeCheck(String skill, String topic, int idx) {
            return Map.of(
                    "question", "What is the most reliable way to confirm you understand '" + topic + "' in " + skill + "?",
                    "options", List.of(
                            "Skimming the title once without practicing",
                            "Explaining the core concept and verifying it on a practical exercise",
                            "Memorizing terms without knowing when to apply them",
                            "Skipping prerequisites and jumping straight to mastery"
                    ),
                    "correctIndex", 1,
                    "explanation", "True mastery requires both conceptual clarity and verified practical application."
            );
        }

        List<Map<String, Object>> quizQuestions(String skill, String category, List<String> milestones) {
            String firstTopic = (milestones != null && !milestones.isEmpty()) ? milestones.get(0) : skill + " Fundamentals";
            return List.of(
                    Map.of(
                            "id", "q1",
                            "question", "Which approach builds real, lasting competence in " + skill + "?",
                            "options", List.of(
                                    "Opening the topic once and marking it done immediately",
                                    "Combining conceptual lessons, worked examples, practice, and assessment",
                                    "Ignoring feedback from wrong answers",
                                    "Avoiding practical exercises altogether"
                            ),
                            "correctIndex", 1,
                            "explanation", "Structured progression through lessons, guided practice, and assessment ensures durable mastery."
                    ),
                    Map.of(
                            "id", "q2",
                            "question", "When practicing '" + firstTopic + "' in " + category + ", what should you do after making a mistake?",
                            "options", List.of(
                                    "Ignore the error and move on quickly",
                                    "Review why the mistake happened and re-test the corrected concept",
                                    "Delete your progress and start a different unrelated skill",
                                    "Assume the assessment is optional"
                            ),
                            "correctIndex", 1,
                            "explanation", "Reviewing mistakes closes mental-model gaps before advancing to harder challenges."
                    ),
                    Map.of(
                            "id", "q3",
                            "question", "Why are prerequisites checked before advancing to higher-tier skills in " + skill + "?",
                            "options", List.of(
                                    "To slow down progress unnecessarily",
                                    "Because advanced techniques rely on foundational concepts and habits",
                                    "Because beginners cannot learn fundamentals",
                                    "To hide the syllabus"
                            ),
                            "correctIndex", 1,
                            "explanation", "Foundational prerequisites prevent confusion when tackling complex multi-step problems."
                    ),
                    Map.of(
                            "id", "q4",
                            "question", "What proves genuine mastery of " + skill + " in LIFEQUEST?",
                            "options", List.of(
                                    "Clicking Start Learning once",
                                    "Completing required lessons, passing the assessment, and submitting practical evidence",
                                    "Reading only the skill title",
                                    "Skipping all practice attempts"
                            ),
                            "correctIndex", 1,
                            "explanation", "Mastery is earned through verified lessons, assessment proficiency, and real-world practical execution."
                    )
            );
        }
    }
}
