package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.Mission;
import com.perumal.lifequest.model.MissionCompletion;
import com.perumal.lifequest.model.SkillCatalog;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.model.UserSkill;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.repository.MissionCompletionRepository;
import com.perumal.lifequest.repository.MissionRepository;
import com.perumal.lifequest.repository.SkillCatalogRepository;
import com.perumal.lifequest.repository.UserAccountRepository;
import com.perumal.lifequest.repository.UserSkillRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.IsoFields;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class MissionEngineService {

    private final MissionRepository missionRepository;
    private final MissionCompletionRepository completionRepository;
    private final XpLedgerService xpLedgerService;
    private final AchievementService achievementService;
    private final AuditLogService auditLogService;
    private final MongoTemplate mongoTemplate;
    private final UserAccountRepository userAccountRepository;
    private final SkillCatalogRepository skillCatalogRepository;
    private final UserSkillRepository userSkillRepository;
    private final ScheduleService scheduleService;
    private final AttributeService attributeService;

    public MissionEngineService(MissionRepository missionRepository,
                                MissionCompletionRepository completionRepository,
                                XpLedgerService xpLedgerService,
                                AchievementService achievementService,
                                AuditLogService auditLogService,
                                MongoTemplate mongoTemplate,
                                UserAccountRepository userAccountRepository,
                                SkillCatalogRepository skillCatalogRepository,
                                UserSkillRepository userSkillRepository,
                                ScheduleService scheduleService,
                                AttributeService attributeService) {
        this.missionRepository = missionRepository;
        this.completionRepository = completionRepository;
        this.xpLedgerService = xpLedgerService;
        this.achievementService = achievementService;
        this.auditLogService = auditLogService;
        this.mongoTemplate = mongoTemplate;
        this.userAccountRepository = userAccountRepository;
        this.skillCatalogRepository = skillCatalogRepository;
        this.userSkillRepository = userSkillRepository;
        this.scheduleService = scheduleService;
        this.attributeService = attributeService;
    }

    public Page<Mission> listMissions(String userId, Enums.MissionCategory category, Enums.MissionStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size);
        Page<Mission> source;
        if (category != null && status != null) {
            source = missionRepository.findByUserIdAndCategoryAndStatusOrderByCreatedAtDesc(userId, category, status, pageable);
        } else if (category != null) {
            source = missionRepository.findByUserIdAndCategoryOrderByCreatedAtDesc(userId, category, pageable);
        } else if (status != null) {
            source = missionRepository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, status, pageable);
        } else {
            source = missionRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        }

        if (status == Enums.MissionStatus.COMPLETED) {
            return source;
        }

        UserAccount account = userAccountRepository.findById(userId).orElse(null);
        UserAccount.QuestPreferences prefs = account != null ? account.getQuestPreferences() : null;
        if (prefs == null || !prefs.isConfigured()) {
            return new PageImpl<>(List.of(), pageable, 0);
        }

        LinkedHashSet<String> seen = new LinkedHashSet<>();
        List<Mission> filtered = new ArrayList<>();
        for (Mission mission : source.getContent()) {
            if (mission.getStatus() == Enums.MissionStatus.COMPLETED
                    || mission.getStatus() == Enums.MissionStatus.CANCELLED
                    || mission.getStatus() == Enums.MissionStatus.FAILED) {
                continue;
            }
            if (mission.getSkillTreeCategory() == null
                    || !prefs.getSelectedSkillTrees().contains(mission.getSkillTreeCategory())) {
                continue;
            }
            String key = mission.getSkillCode() != null
                    ? mission.getSkillCode() + "|" + mission.getCategory()
                    : mission.getTitle().trim().toLowerCase();
            if (seen.add(key)) {
                filtered.add(mission);
            }
        }
        return new PageImpl<>(filtered, pageable, filtered.size());
    }

    public Map<String, Object> getQuestPreferences(String userId) {
        UserAccount account = userAccountRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player account not found"));
        UserAccount.QuestPreferences prefs = account.getQuestPreferences();
        if (prefs == null) {
            prefs = new UserAccount.QuestPreferences();
        }
        List<Enums.SkillTreeCategory> available = skillCatalogRepository.findAll().stream()
                .map(SkillCatalog::getTreeCategory)
                .distinct()
                .sorted(java.util.Comparator.comparing(Enum::name))
                .toList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("configured", prefs.isConfigured());
        result.put("selectedSkillTrees", prefs.getSelectedSkillTrees());
        result.put("availableSkillTrees", available);
        return result;
    }

    public Map<String, Object> saveQuestPreferences(String userId, RpgDtos.QuestPreferencesRequest req) {
        if (req == null || req.selectedSkillTrees() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Quest preference selection is required");
        }
        LinkedHashSet<Enums.SkillTreeCategory> selected = new LinkedHashSet<>();
        for (Enums.SkillTreeCategory category : req.selectedSkillTrees()) {
            if (category != null) {
                selected.add(category);
            }
        }
        LinkedHashSet<Enums.SkillTreeCategory> catalogTrees = new LinkedHashSet<>(
                skillCatalogRepository.findAll().stream().map(SkillCatalog::getTreeCategory).toList());
        if (!catalogTrees.containsAll(selected)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Selection must use an existing Skill Tree");
        }

        UserAccount account = userAccountRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player account not found"));
        UserAccount.QuestPreferences prefs = account.getQuestPreferences();
        if (prefs == null) {
            prefs = new UserAccount.QuestPreferences();
        }
        prefs.setSelectedSkillTrees(new ArrayList<>(selected));
        prefs.setConfigured(true);
        prefs.setLastGeneratedCycleKey(null);
        account.setQuestPreferences(prefs);
        account.setUpdatedAt(Instant.now());
        userAccountRepository.save(account);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("configured", true);
        result.put("selectedSkillTrees", prefs.getSelectedSkillTrees());
        result.put("saved", true);
        return result;
    }

    public List<Mission> generateSelectedQuests(String userId) {
        UserAccount account = userAccountRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player account not found"));
        UserAccount.QuestPreferences prefs = account.getQuestPreferences();
        if (prefs == null || !prefs.isConfigured() || prefs.getSelectedSkillTrees().isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Save at least one existing Skill Tree selection before generating quests");
        }

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        String weekKey = today.getYear() + "-W" + today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
        String generationCycleKey = today + "|" + weekKey + "|" + prefs.getSelectedSkillTrees().stream()
                .map(Enum::name)
                .sorted()
                .collect(java.util.stream.Collectors.joining(","));
        if (generationCycleKey.equals(prefs.getLastGeneratedCycleKey())) {
            return List.of();
        }
        List<Mission> generated = new ArrayList<>();
        int limit = 6;
        int freeMinutes = scheduleService.getLargestFreeQuestWindowMinutes(
                userId, ScheduleService.dayGroupForDate(today));
        for (Enums.SkillTreeCategory tree : prefs.getSelectedSkillTrees()) {
            if (generated.size() >= limit) break;
            int generatedForTree = 0;
            List<SkillCatalog> skills = skillCatalogRepository.findAll().stream()
                    .filter(skill -> skill.getTreeCategory() == tree)
                    .sorted(java.util.Comparator.comparingInt(SkillCatalog::getTier)
                            .thenComparing(SkillCatalog::getName))
                    .toList();
            for (SkillCatalog skill : skills) {
                if (generated.size() >= limit) break;
                if (generatedForTree >= 2) break;
                boolean weekly = generated.size() % 2 == 1;
                String cycleKey = (weekly ? "WEEKLY:" : "DAILY:") + (weekly ? weekKey : today)
                        + ":" + skill.getCode();
                List<Mission> allUserMissions = missionRepository.findByUserId(userId);
                if (allUserMissions.stream().anyMatch(mission ->
                        cycleKey.equals(mission.getCycleDateKey())
                                && skill.getCode().equals(mission.getSkillCode()))) {
                    continue;
                }
                List<Mission> existingForSkill = missionRepository.findByUserId(userId).stream()
                        .filter(mission -> skill.getCode().equals(mission.getSkillCode()))
                        .toList();
                if (existingForSkill.stream().anyMatch(mission ->
                        mission.getStatus() == Enums.MissionStatus.CANCELLED
                                || mission.getStatus() == Enums.MissionStatus.AVAILABLE
                                || mission.getStatus() == Enums.MissionStatus.ACTIVE
                                || mission.getStatus() == Enums.MissionStatus.POSTPONED)) {
                    continue;
                }

                Mission mission = new Mission();
                mission.setUserId(userId);
                mission.setCategory(weekly ? Enums.MissionCategory.WEEKLY : Enums.MissionCategory.DAILY);
                mission.setTitle((weekly ? "Weekly" : "Daily") + ": " + skill.getName());
                mission.setDescription("Complete a structured mastery objective from the existing "
                        + tree.getDisplayName() + " skill catalog.");
                mission.setDifficulty(skill.getTier() <= 1 ? Enums.MissionDifficulty.EASY
                        : skill.getTier() == 2 ? Enums.MissionDifficulty.MEDIUM
                        : Enums.MissionDifficulty.HARD);
                mission.setObjective(skill.getPracticalChallenge());
                mission.setRequiredTasks(skill.getLearningMilestones());
                int estimatedMinutes = weekly
                        ? Math.min(90, Math.max(30, freeMinutes * 2))
                        : Math.min(tree == Enums.SkillTreeCategory.PHYSICAL ? 35 : 45, freeMinutes);
                mission.setExpectedDurationMinutes(Math.max(30, estimatedMinutes));
                mission.setXpReward(Math.min(80L, Math.max(15L, skill.getXpReward())));
                mission.setActivityCategory(activityCategoryFor(tree));
                mission.setTargetAttribute(skill.getTargetAttribute());
                mission.setSkillTreeCategory(tree);
                mission.setSkillCode(skill.getCode());
                mission.setCompletionCriteria(skill.getAssessmentCriteria());
                mission.setEvidenceRequirements("Submit concrete evidence for \"" + skill.getName()
                        + "\": practical artifact, score, output, or verified learning summary.");
                mission.setDueDate(Instant.now().plusSeconds(weekly ? 7L * 24L * 60L * 60L : 24L * 60L * 60L));
                mission.setStatus(Enums.MissionStatus.AVAILABLE);
                mission.setCycleDateKey(cycleKey);
                mission.setCreatedAt(Instant.now());
                mission.setUpdatedAt(Instant.now());
                generated.add(missionRepository.save(mission));
                generatedForTree++;
            }
        }
        auditLogService.record(userId, "SKILL_QUESTS_GENERATED", "missions", userId,
                "Generated " + generated.size() + " quest(s) for " + prefs.getSelectedSkillTrees().size()
                        + " selected Skill Tree(s)");
        prefs.setLastGeneratedCycleKey(generationCycleKey);
        account.setQuestPreferences(prefs);
        account.setUpdatedAt(Instant.now());
        userAccountRepository.save(account);
        return generated;
    }

    private Enums.ActivityCategory activityCategoryFor(Enums.SkillTreeCategory tree) {
        return switch (tree) {
            case PHYSICAL -> Enums.ActivityCategory.FITNESS;
            case CYBERSECURITY -> Enums.ActivityCategory.CYBERSECURITY;
            case PROGRAMMING, COMPUTER_SCIENCE, FULL_STACK, AI_ML_LLMS
                    -> Enums.ActivityCategory.PROGRAMMING;
            case KNOWLEDGE, TAMIL_NADU, APTITUDE
                    -> Enums.ActivityCategory.STUDY;
            default -> Enums.ActivityCategory.WEEKLY_GOAL;
        };
    }

    public Mission getMission(String userId, String missionId) {
        return missionRepository.findByIdAndUserId(missionId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Mission not found"));
    }

    public Mission createMission(String userId, RpgDtos.CreateMissionRequest req, boolean aiGenerated, String aiRationale, String cycleDateKey) {
        long validatedXp = calculateAuthorizedXp(req.activityCategory(), req.difficulty(), req.requestedXpReward());

        Instant now = Instant.now();
        Mission mission = new Mission();
        mission.setUserId(userId);
        mission.setTitle(req.title().trim());
        mission.setCategory(req.category());
        mission.setDescription(req.description().trim());
        mission.setDifficulty(req.difficulty());
        mission.setObjective(req.objective().trim());
        mission.setRequiredTasks(req.requiredTasks() != null ? req.requiredTasks() : List.of());
        mission.setExpectedDurationMinutes(req.expectedDurationMinutes() != null ? req.expectedDurationMinutes() : 45);
        mission.setXpReward(validatedXp);
        mission.setActivityCategory(req.activityCategory());
        mission.setTargetAttribute(req.targetAttribute());
        mission.setCompletionCriteria(req.completionCriteria().trim());
        mission.setEvidenceRequirements(req.evidenceRequirements().trim());
        mission.setDueDate(req.dueDate());
        mission.setStatus(Enums.MissionStatus.AVAILABLE);
        mission.setAiGenerated(aiGenerated);
        mission.setAiRationale(aiRationale);
        mission.setCycleDateKey(cycleDateKey);
        mission.setCreatedAt(now);
        mission.setUpdatedAt(now);

        Mission saved = missionRepository.save(mission);
        auditLogService.record(userId, aiGenerated ? "AI_MISSION_CREATED" : "MISSION_CREATED",
                "missions", saved.getId(), saved.getTitle() + " (" + validatedXp + " XP)");
        return saved;
    }

    public long calculateAuthorizedXp(Enums.ActivityCategory category, Enums.MissionDifficulty difficulty, Long requested) {
        long base = category != null && category.getDefaultXp() > 0 ? category.getDefaultXp() : 20L;
        long difficultyCap = switch (difficulty) {
            case EASY -> 30L;
            case MEDIUM -> 50L;
            case HARD -> 80L;
            case BOSS -> 120L;
            case ADAPTIVE -> 50L;
        };
        if (requested == null || requested <= 0) {
            return Math.min(base, difficultyCap);
        }
        return Math.max(10L, Math.min(requested, difficultyCap));
    }

    public Mission activateMission(String userId, String missionId) {
        Mission mission = getMission(userId, missionId);
        if (mission.getStatus() == Enums.MissionStatus.COMPLETED) {
            throw new BusinessException(HttpStatus.CONFLICT, "Completed missions cannot be reactivated");
        }
        mission.setStatus(Enums.MissionStatus.ACTIVE);
        mission.setUpdatedAt(Instant.now());
        return missionRepository.save(mission);
    }

    public Mission postponeMission(String userId, String missionId, RpgDtos.PostponeMissionRequest req) {
        Mission mission = getMission(userId, missionId);
        if (mission.getStatus() == Enums.MissionStatus.COMPLETED) {
            throw new BusinessException(HttpStatus.CONFLICT, "Completed missions cannot be postponed");
        }
        mission.setStatus(Enums.MissionStatus.POSTPONED);
        if (req != null && req.newDueDate() != null) {
            mission.setDueDate(req.newDueDate());
        }
        mission.setUpdatedAt(Instant.now());
        return missionRepository.save(mission);
    }

    public Mission resumeMission(String userId, String missionId) {
        Mission mission = getMission(userId, missionId);
        if (mission.getStatus() == Enums.MissionStatus.COMPLETED) {
            throw new BusinessException(HttpStatus.CONFLICT, "Completed missions cannot be resumed");
        }
        if (mission.getStatus() == Enums.MissionStatus.CANCELLED) {
            throw new BusinessException(HttpStatus.CONFLICT, "Rejected missions cannot be resumed");
        }
        mission.setStatus(Enums.MissionStatus.ACTIVE);
        mission.setUpdatedAt(Instant.now());
        return missionRepository.save(mission);
    }

    public Mission cancelMission(String userId, String missionId) {
        Mission mission = getMission(userId, missionId);
        if (mission.getStatus() == Enums.MissionStatus.COMPLETED) {
            throw new BusinessException(HttpStatus.CONFLICT, "Completed missions cannot be cancelled");
        }
        mission.setStatus(Enums.MissionStatus.CANCELLED);
        mission.setUpdatedAt(Instant.now());
        return missionRepository.save(mission);
    }

    public Map<String, Object> completeMission(String userId, String missionId, RpgDtos.CompleteMissionRequest req) {
        Mission mission = getMission(userId, missionId);

        // Idempotent replay support for offline sync queue
        Optional<MissionCompletion> existingCompletion = completionRepository.findByUserIdAndMissionId(userId, missionId);
        if (existingCompletion.isPresent()) {
            MissionCompletion existing = existingCompletion.get();
            if (req.clientSyncId() != null && req.clientSyncId().equals(existing.getClientSyncId())) {
                Map<String, Object> idempotentRes = new LinkedHashMap<>();
                idempotentRes.put("mission", mission);
                idempotentRes.put("completion", existing);
                idempotentRes.put("duplicateSynced", true);
                return idempotentRes;
            }
            throw new BusinessException(HttpStatus.CONFLICT, "Mission already completed; duplicate XP awards are blocked");
        }

        if (mission.getStatus() == Enums.MissionStatus.COMPLETED || mission.getStatus() == Enums.MissionStatus.CANCELLED) {
            throw new BusinessException(HttpStatus.CONFLICT, "Mission cannot be completed in status " + mission.getStatus());
        }
        if (mission.getStatus() != Enums.MissionStatus.ACTIVE) {
            throw new BusinessException(HttpStatus.CONFLICT, "Accept/start the mission before submitting completion evidence");
        }

        // Prevent empty or trivial planning-only evidence before locking mission status
        String combinedEvidence = req.evidence().trim() + " | Learning outcome: " + req.learningOutcome().trim();
        if (combinedEvidence.length() < 8) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Meaningful completion evidence is required before XP can be awarded");
        }

        Instant now = Instant.now();
        // Atomic conditional state transition prevents concurrent double-reward race conditions
        Query lockQuery = new Query(Criteria.where("_id").is(missionId)
                .and("userId").is(userId)
                .and("status").nin(Enums.MissionStatus.COMPLETED, Enums.MissionStatus.CANCELLED));
        Update lockUpdate = new Update()
                .set("status", Enums.MissionStatus.COMPLETED)
                .set("completionTimestamp", now)
                .set("updatedAt", now);
        Mission savedMission = mongoTemplate.findAndModify(
                lockQuery, lockUpdate, FindAndModifyOptions.options().returnNew(true), Mission.class);
        if (savedMission == null) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "Mission already completed or cancelled; duplicate XP awards are blocked");
        }

        String effectiveSyncId = (req.clientSyncId() != null && !req.clientSyncId().isBlank())
                ? req.clientSyncId().trim()
                : "MSN:" + savedMission.getId();

        XpTransaction xpTx;
        try {
            xpTx = xpLedgerService.awardVerifiedXp(
                    userId,
                    savedMission.getId(),
                    null,
                    savedMission.getActivityCategory(),
                    savedMission.getXpReward(),
                    combinedEvidence,
                    effectiveSyncId,
                    "Completed mission: " + savedMission.getTitle()
            );
        } catch (RuntimeException ex) {
            // Roll back mission status lock if XP validation/write failed
            mongoTemplate.updateFirst(
                    new Query(Criteria.where("_id").is(missionId).and("userId").is(userId)),
                    new Update().set("status", mission.getStatus()).unset("completionTimestamp").set("updatedAt", Instant.now()),
                    Mission.class
            );
            throw ex;
        }

        MissionCompletion completion = new MissionCompletion();
        completion.setUserId(userId);
        completion.setMissionId(savedMission.getId());
        completion.setXpTransactionId(xpTx.getId());
        completion.setEvidenceSubmitted(req.evidence().trim());
        completion.setLearningOutcome(req.learningOutcome().trim());
        completion.setDurationMinutesSpent(req.durationMinutesSpent());
        completion.setCompletedAt(now);
        completion.setClientSyncId(effectiveSyncId);
        MissionCompletion savedCompletion = completionRepository.save(completion);

        if (savedMission.getSkillCode() != null && !savedMission.getSkillCode().isBlank()) {
            SkillCatalog skill = skillCatalogRepository.findByCode(savedMission.getSkillCode()).orElse(null);
            if (skill != null) {
                UserSkill progress = userSkillRepository.findByUserIdAndSkillCode(userId, skill.getCode()).orElse(new UserSkill());
                progress.setUserId(userId);
                progress.setSkillCode(skill.getCode());
                if (progress.getStatus() != Enums.SkillStatus.UNLOCKED) {
                    progress.setStatus(Enums.SkillStatus.IN_PROGRESS);
                }
                progress.setCompletionEvidence(combinedEvidence);
                userSkillRepository.save(progress);
            }
        }

        if (savedMission.getTargetAttribute() != null) {
            attributeService.awardProgressionFromCompletion(
                    userId,
                    savedMission.getTargetAttribute(),
                    savedMission.getXpReward(),
                    "Completed mission: " + savedMission.getTitle()
            );
        }

        var unlockedAchievements = achievementService.evaluateAndUnlock(userId);
        auditLogService.record(userId, "MISSION_COMPLETE", "missions", mission.getId(),
                "Completed mission for +" + mission.getXpReward() + " XP");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("mission", savedMission);
        result.put("completion", savedCompletion);
        result.put("xpTransaction", xpTx);
        result.put("newlyUnlockedAchievements", unlockedAchievements);
        return result;
    }
}
