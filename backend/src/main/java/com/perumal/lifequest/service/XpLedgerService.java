package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.model.DailyLog;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.repository.DailyLogRepository;
import com.perumal.lifequest.repository.PlayerProfileRepository;
import com.perumal.lifequest.repository.XpTransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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

    public XpLedgerService(XpTransactionRepository xpRepository,
                           PlayerProfileRepository profileRepository,
                           DailyLogRepository dailyLogRepository,
                           LevelAndClassService levelAndClassService,
                           NotificationService notificationService,
                           AuditLogService auditLogService) {
        this.xpRepository = xpRepository;
        this.profileRepository = profileRepository;
        this.dailyLogRepository = dailyLogRepository;
        this.levelAndClassService = levelAndClassService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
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

        Instant now = Instant.now();
        XpTransaction tx = new XpTransaction();
        tx.setUserId(userId);
        tx.setMissionId(missionId);
        tx.setActivityId(activityId);
        tx.setActivityCategory(category);
        tx.setXpAmount(xpAmount);
        tx.setCompletionEvidence(evidence.trim());
        tx.setCompletionTimestamp(now);
        tx.setVerificationStatus(Enums.VerificationStatus.VERIFIED);
        tx.setTransactionUid("TX-" + UUID.randomUUID());
        if (clientSyncId != null && !clientSyncId.isBlank()) {
            tx.setClientSyncId(clientSyncId.trim());
        }
        tx.setNote(note);

        XpTransaction saved = xpRepository.save(tx);
        applyXpToProfileAndStreak(userId, xpAmount, now, missionId);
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

        long newTotal = Math.max(0L, profile.getTotalXp() + deltaXp);
        long appliedDelta = newTotal - profile.getTotalXp();

        XpTransaction tx = new XpTransaction();
        tx.setUserId(userId);
        tx.setActivityCategory(Enums.ActivityCategory.ADJUSTMENT);
        tx.setXpAmount(appliedDelta);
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

    private void applyXpToProfileAndStreak(String userId, long deltaXp, Instant eventTime, String missionId) {
        PlayerProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player profile not found"));

        int previousLevel = profile.getLevel();
        profile.setTotalXp(Math.max(0L, profile.getTotalXp() + deltaXp));
        levelAndClassService.recalculateLevel(profile);

        LocalDate today = eventTime.atZone(ZoneOffset.UTC).toLocalDate();
        LocalDate lastActive = profile.getLastActiveDate();
        if (lastActive == null) {
            profile.setCurrentStreak(1);
        } else if (lastActive.equals(today.minusDays(1))) {
            profile.setCurrentStreak(profile.getCurrentStreak() + 1);
        } else if (!lastActive.equals(today)) {
            profile.setCurrentStreak(1);
        }
        profile.setBestStreak(Math.max(profile.getBestStreak(), profile.getCurrentStreak()));
        profile.setLastActiveDate(today);
        profile.setUpdatedAt(eventTime);
        profileRepository.save(profile);

        DailyLog log = dailyLogRepository.findByUserIdAndLogDate(userId, today)
                .orElseGet(() -> {
                    DailyLog d = new DailyLog();
                    d.setUserId(userId);
                    d.setLogDate(today);
                    d.setDayStartedAt(eventTime);
                    return d;
                });
        log.setXpEarned(log.getXpEarned() + deltaXp);
        if (missionId != null && !log.getCompletedMissionIds().contains(missionId)) {
            log.getCompletedMissionIds().add(missionId);
        }
        dailyLogRepository.save(log);

        if (profile.getLevel() > previousLevel) {
            notificationService.notifyIfEnabled(
                    userId,
                    Enums.NotificationType.LEVEL_UP,
                    "Level Up! Reached Level " + profile.getLevel(),
                    "Congratulations! You ascended to Level " + profile.getLevel() + " (" + profile.getRank() + ") through verified action.",
                    "/profile"
            );
        }
    }

    public Page<XpTransaction> getHistory(String userId, int page, int size) {
        return xpRepository.findByUserIdOrderByCompletionTimestampDesc(userId, PageRequest.of(page, size));
    }

    public Map<String, Object> getSummary(String userId) {
        Instant now = Instant.now();
        LocalDate today = now.atZone(ZoneOffset.UTC).toLocalDate();
        Instant startOfDay = today.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant startOfWeek = today.minusDays(6).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant startOfMonth = today.withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<XpTransaction> all = xpRepository.findByUserIdOrderByCompletionTimestampDesc(userId);
        long dailyXp = 0L;
        long weeklyXp = 0L;
        long monthlyXp = 0L;
        long totalXp = 0L;
        Map<String, Long> byCategory = new LinkedHashMap<>();

        for (XpTransaction tx : all) {
            totalXp += tx.getXpAmount();
            Instant ts = tx.getCompletionTimestamp();
            if (ts != null) {
                if (!ts.isBefore(startOfDay)) dailyXp += tx.getXpAmount();
                if (!ts.isBefore(startOfWeek)) weeklyXp += tx.getXpAmount();
                if (!ts.isBefore(startOfMonth)) monthlyXp += tx.getXpAmount();
            }
            String cat = tx.getActivityCategory() != null ? tx.getActivityCategory().name() : "OTHER";
            byCategory.merge(cat, tx.getXpAmount(), Long::sum);
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("dailyXp", dailyXp);
        summary.put("weeklyXp", weeklyXp);
        summary.put("monthlyXp", monthlyXp);
        summary.put("totalXp", totalXp);
        summary.put("transactionCount", all.size());
        summary.put("categoryBreakdown", byCategory);
        return summary;
    }
}
