package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.Mission;
import com.perumal.lifequest.model.MissionCompletion;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.repository.MissionCompletionRepository;
import com.perumal.lifequest.repository.MissionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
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

    public MissionEngineService(MissionRepository missionRepository,
                                MissionCompletionRepository completionRepository,
                                XpLedgerService xpLedgerService,
                                AchievementService achievementService,
                                AuditLogService auditLogService) {
        this.missionRepository = missionRepository;
        this.completionRepository = completionRepository;
        this.xpLedgerService = xpLedgerService;
        this.achievementService = achievementService;
        this.auditLogService = auditLogService;
    }

    public Page<Mission> listMissions(String userId, Enums.MissionCategory category, Enums.MissionStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size);
        if (category != null && status != null) {
            return missionRepository.findByUserIdAndCategoryAndStatusOrderByCreatedAtDesc(userId, category, status, pageable);
        }
        if (category != null) {
            return missionRepository.findByUserIdAndCategoryOrderByCreatedAtDesc(userId, category, pageable);
        }
        if (status != null) {
            return missionRepository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, status, pageable);
        }
        return missionRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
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

        // Prevent empty or trivial planning-only evidence
        String combinedEvidence = req.evidence().trim() + " | Learning outcome: " + req.learningOutcome().trim();
        XpTransaction xpTx = xpLedgerService.awardVerifiedXp(
                userId,
                mission.getId(),
                null,
                mission.getActivityCategory(),
                mission.getXpReward(),
                combinedEvidence,
                req.clientSyncId(),
                "Completed mission: " + mission.getTitle()
        );

        Instant now = Instant.now();
        MissionCompletion completion = new MissionCompletion();
        completion.setUserId(userId);
        completion.setMissionId(mission.getId());
        completion.setXpTransactionId(xpTx.getId());
        completion.setEvidenceSubmitted(req.evidence().trim());
        completion.setLearningOutcome(req.learningOutcome().trim());
        completion.setDurationMinutesSpent(req.durationMinutesSpent());
        completion.setCompletedAt(now);
        completion.setClientSyncId(req.clientSyncId());
        MissionCompletion savedCompletion = completionRepository.save(completion);

        mission.setStatus(Enums.MissionStatus.COMPLETED);
        mission.setCompletionTimestamp(now);
        mission.setUpdatedAt(now);
        Mission savedMission = missionRepository.save(mission);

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
