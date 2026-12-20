package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.model.DailyLog;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.repository.DailyLogRepository;
import com.perumal.lifequest.repository.PlayerProfileRepository;
import com.perumal.lifequest.repository.XpTransactionRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class XpLedgerService {

    private final XpTransactionRepository xpRepository;
    private final PlayerProfileRepository profileRepository;
    private final DailyLogRepository dailyLogRepository;
    private final LevelAndClassService levelAndClassService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final MongoTemplate mongoTemplate;

    public XpLedgerService(XpTransactionRepository xpRepository,
                           PlayerProfileRepository profileRepository,
                           DailyLogRepository dailyLogRepository,
                           LevelAndClassService levelAndClassService,
                           NotificationService notificationService,
                           AuditLogService auditLogService,
                           MongoTemplate mongoTemplate) {
        this.xpRepository = xpRepository;
        this.profileRepository = profileRepository;
        this.dailyLogRepository = dailyLogRepository;
        this.levelAndClassService = levelAndClassService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.mongoTemplate = mongoTemplate;
    }

    public XpTransaction awardVerifiedXp(String userId,
                                         String missionId,
                                         String activityId,
                                         Enums.ActivityCategory category,
                                         long xpAmount,
                                         String evidence,
                                         String clientSyncId,
                                         String note) {
        if (xpAmount <= 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Verified XP amount must be positive");
        }
        if (evidence == null || evidence.trim().length() < 8) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Meaningful completion evidence is required before XP can be awarded");
        }

        if (clientSyncId != null && !clientSyncId.isBlank()) {
            Optional<XpTransaction> existing = xpRepository.findByUserIdAndClientSyncId(userId, clientSyncId.trim());
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        PlayerProfile profileBefore = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player profile not found"));
        long prevTotal = profileBefore.getTotalXp();
        long newTotal = Math.max(0L, prevTotal + xpAmount);

        Instant now = Instant.now();
        XpTransaction tx = new XpTransaction();
        tx.setUserId(userId);
        tx.setMissionId(missionId);
        tx.setActivityId(activityId);
        tx.setActivityCategory(category);
        tx.setXpAmount(xpAmount);
        tx.setPreviousTotalXp(prevTotal);
        tx.setNewTotalXp(newTotal);
        tx.setCompletionEvidence(evidence.trim());
        tx.setCompletionTimestamp(now);
        tx.setVerificationStatus(Enums.VerificationStatus.VERIFIED);
        tx.setTransactionUid("TX-" + UUID.randomUUID());
        if (clientSyncId != null && !clientSyncId.isBlank()) {
            tx.setClientSyncId(clientSyncId.trim());
        }
        tx.setNote(note);

        XpTransaction saved;
        try {
            saved = xpRepository.save(tx);
        } catch (DuplicateKeyException dup) {
            if (clientSyncId != null && !clientSyncId.isBlank()) {
                return xpRepository.findByUserIdAndClientSyncId(userId, clientSyncId.trim()).orElseThrow(() -> dup);
            }
            throw dup;
        }

        long atomicNewTotal = applyXpToProfileAndStreak(userId, xpAmount, now, missionId);
        long atomicPrevTotal = Math.max(0L, atomicNewTotal - xpAmount);
        if (saved.getNewTotalXp() == null || saved.getNewTotalXp() != atomicNewTotal
                || saved.getPreviousTotalXp() == null || saved.getPreviousTotalXp() != atomicPrevTotal) {
            saved.setPreviousTotalXp(atomicPrevTotal);
            saved.setNewTotalXp(atomicNewTotal);
            saved = xpRepository.save(saved);
        }
        auditLogService.record(userId, "XP_AWARDED", "xp_transactions", saved.getId(),
                "+" + xpAmount + " XP (" + category + ")");
        return saved;
    }

    public XpTransaction recordAuditedAdjustment(String userId, long deltaXp, String reason) {
        if (reason == null || reason.trim().length() < 8) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Adjustment reason is required");
        }
        PlayerProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player profile not found"));

        long prevTotal = profile.getTotalXp();
        long newTotal = Math.max(0L, prevTotal + deltaXp);
        long appliedDelta = newTotal - prevTotal;

        XpTransaction tx = new XpTransaction();
        tx.setUserId(userId);
        tx.setActivityCategory(Enums.ActivityCategory.ADJUSTMENT);
        tx.setXpAmount(appliedDelta);
        tx.setPreviousTotalXp(prevTotal);
        tx.setNewTotalXp(newTotal);
        tx.setCompletionEvidence("Audited ledger adjustment: " + reason.trim());
        tx.setCompletionTimestamp(Instant.now());
        tx.setVerificationStatus(Enums.VerificationStatus.AUDITED_ADJUSTMENT);
        tx.setTransactionUid("ADJ-" + UUID.randomUUID());
        tx.setNote(reason.trim());
        XpTransaction saved = xpRepository.save(tx);

        profile.setTotalXp(newTotal);
        levelAndClassService.recalculateLevel(profile);
        profile.setUpdatedAt(Instant.now());
        profileRepository.save(profile);

        auditLogService.record(userId, "XP_ADJUSTMENT", "xp_transactions", saved.getId(),
                "Adjusted XP by " + appliedDelta + ": " + reason.trim());
        return saved;
    }

    private long applyXpToProfileAndStreak(String userId, long deltaXp, Instant eventTime, String missionId) {
        PlayerProfile existing = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player profile not found"));

        int previousLevel = existing.getLevel();
        LocalDate today = eventTime.atZone(ZoneOffset.UTC).toLocalDate();

        // Atomic $inc prevents lost XP updates when multiple sources award XP concurrently
        PlayerProfile incProfile = mongoTemplate.findAndModify(
                new Query(Criteria.where("userId").is(userId)),
                new Update().inc("totalXp", deltaXp).set("updatedAt", eventTime),
                FindAndModifyOptions.options().returnNew(true),
                PlayerProfile.class
        );
        if (incProfile == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "Player profile not found");
        }
        if (incProfile.getTotalXp() < 0L) {
            incProfile.setTotalXp(0L);
        }

        levelAndClassService.recalculateLevel(incProfile);

        LocalDate lastActive = incProfile.getLastActiveDate();
        int newStreak = incProfile.getCurrentStreak();
        if (lastActive == null) {
            newStreak = 1;
        } else if (lastActive.equals(today.minusDays(1))) {
            newStreak = newStreak + 1;
        } else if (!lastActive.equals(today)) {
            newStreak = 1;
        }
        int bestStreak = Math.max(incProfile.getBestStreak(), newStreak);

        mongoTemplate.updateFirst(
                new Query(Criteria.where("userId").is(userId).and("totalXp").is(incProfile.getTotalXp())),
                new Update()
                        .set("level", incProfile.getLevel())
                        .set("rank", incProfile.getRank())
                        .set("currentLevelXp", incProfile.getCurrentLevelXp())
                        .set("xpForNextLevel", incProfile.getXpForNextLevel())
                        .set("currentStreak", newStreak)
                        .set("bestStreak", bestStreak)
                        .set("lastActiveDate", today)
                        .set("updatedAt", eventTime),
                PlayerProfile.class
        );

        DailyLog log = dailyLogRepository.findByUserIdAndLogDate(userId, today)
                .orElseGet(() -> {
                    DailyLog d = new DailyLog();
                    d.setUserId(userId);
                    d.setLogDate(today);
                    d.setDayStartedAt(eventTime);
                    try {
                        return dailyLogRepository.save(d);
                    } catch (DuplicateKeyException ignored) {
                        return dailyLogRepository.findByUserIdAndLogDate(userId, today).orElse(d);
                    }
                });
        Update logUpdate = new Update().inc("xpEarned", deltaXp);
        if (missionId != null) {
            logUpdate.addToSet("completedMissionIds", missionId);
        }
        mongoTemplate.updateFirst(new Query(Criteria.where("_id").is(log.getId())), logUpdate, DailyLog.class);

        if (incProfile.getLevel() > previousLevel) {
            notificationService.notifyIfEnabled(
                    userId,
                    Enums.NotificationType.LEVEL_UP,
                    "Level Up! Reached Level " + incProfile.getLevel(),
                    "Congratulations! You ascended to Level " + incProfile.getLevel() + " (" + incProfile.getRank() + ") through verified action.",
                    "/profile"
            );
        }
        return incProfile.getTotalXp();
    }

    public Page<XpTransaction> getHistory(String userId, int page, int size) {
        return xpRepository.findByUserIdOrderByCompletionTimestampDesc(userId, PageRequest.of(page, size));
    }

    public Map<String, Object> getSummary(String userId) {
        PlayerProfile profile = profileRepository.findByUserId(userId).orElse(null);
        return getWindowSummary(userId, profile != null ? profile.getTotalXp() : 0L, true);
    }

    /** Fast indexed window summary for dashboard/stats (avoids scanning full XP history into RAM). */
    public Map<String, Object> getWindowSummary(String userId, long authoritativeTotalXp) {
        return getWindowSummary(userId, authoritativeTotalXp, false);
    }

    private Map<String, Object> getWindowSummary(String userId, long authoritativeTotalXp, boolean includeAllCategoryBreakdown) {
        Instant now = Instant.now();
        LocalDate today = now.atZone(ZoneOffset.UTC).toLocalDate();
        Instant startOfDay = today.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant startOfWeek = today.minusDays(6).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant startOfMonth = today.withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant earliest = startOfWeek.isBefore(startOfMonth) ? startOfWeek : startOfMonth;

        Query q = new Query(Criteria.where("userId").is(userId));
        if (!includeAllCategoryBreakdown) {
            q.addCriteria(Criteria.where("completionTimestamp").gte(earliest));
        }
        q.fields().include("xpAmount").include("activityCategory").include("completionTimestamp");
        List<XpTransaction> rows = mongoTemplate.find(q, XpTransaction.class);

        long dailyXp = 0L;
        long weeklyXp = 0L;
        long monthlyXp = 0L;
        long scannedTotal = 0L;
        Map<String, Long> byCategory = new LinkedHashMap<>();

        for (XpTransaction tx : rows) {
            scannedTotal += tx.getXpAmount();
            Instant ts = tx.getCompletionTimestamp();
            if (ts != null) {
                if (!ts.isBefore(startOfDay)) dailyXp += tx.getXpAmount();
                if (!ts.isBefore(startOfWeek)) weeklyXp += tx.getXpAmount();
                if (!ts.isBefore(startOfMonth)) monthlyXp += tx.getXpAmount();
            }
            String cat = tx.getActivityCategory() != null ? tx.getActivityCategory().name() : "OTHER";
            byCategory.merge(cat, tx.getXpAmount(), Long::sum);
        }

        long txCount = includeAllCategoryBreakdown
                ? rows.size()
                : mongoTemplate.count(new Query(Criteria.where("userId").is(userId)), XpTransaction.class);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("dailyXp", dailyXp);
        summary.put("weeklyXp", weeklyXp);
        summary.put("monthlyXp", monthlyXp);
        summary.put("totalXp", includeAllCategoryBreakdown ? scannedTotal : authoritativeTotalXp);
        summary.put("transactionCount", (int) txCount);
        summary.put("categoryBreakdown", byCategory);
        return summary;
    }
}
