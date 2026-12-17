package com.perumal.lifequest.service;

import com.perumal.lifequest.model.AuditLog;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.repository.AiConversationRepository;
import com.perumal.lifequest.repository.AiMessageRepository;
import com.perumal.lifequest.repository.AuditLogRepository;
import com.perumal.lifequest.repository.CharacterAttributeRepository;
import com.perumal.lifequest.repository.DailyLogRepository;
import com.perumal.lifequest.repository.MissionCompletionRepository;
import com.perumal.lifequest.repository.MissionRepository;
import com.perumal.lifequest.repository.MonthlyReportRepository;
import com.perumal.lifequest.repository.NotificationRepository;
import com.perumal.lifequest.repository.PlayerProfileRepository;
import com.perumal.lifequest.repository.UserAccountRepository;
import com.perumal.lifequest.repository.UserAchievementRepository;
import com.perumal.lifequest.repository.UserSkillRepository;
import com.perumal.lifequest.repository.WeeklyReportRepository;
import com.perumal.lifequest.repository.WorkoutRecordRepository;
import com.perumal.lifequest.repository.XpTransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class PrivacyExportService {

    private final UserAccountRepository userAccountRepository;
    private final PlayerProfileRepository profileRepository;
    private final CharacterAttributeRepository attributeRepository;
    private final XpTransactionRepository xpRepository;
    private final MissionRepository missionRepository;
    private final MissionCompletionRepository completionRepository;
    private final UserAchievementRepository achievementRepository;
    private final UserSkillRepository skillRepository;
    private final WorkoutRecordRepository workoutRepository;
    private final DailyLogRepository dailyLogRepository;
    private final WeeklyReportRepository weeklyReportRepository;
    private final MonthlyReportRepository monthlyReportRepository;
    private final AiConversationRepository conversationRepository;
    private final AiMessageRepository messageRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditLogService auditLogService;

    public PrivacyExportService(UserAccountRepository userAccountRepository,
                                PlayerProfileRepository profileRepository,
                                CharacterAttributeRepository attributeRepository,
                                XpTransactionRepository xpRepository,
                                MissionRepository missionRepository,
                                MissionCompletionRepository completionRepository,
                                UserAchievementRepository achievementRepository,
                                UserSkillRepository skillRepository,
                                WorkoutRecordRepository workoutRepository,
                                DailyLogRepository dailyLogRepository,
                                WeeklyReportRepository weeklyReportRepository,
                                MonthlyReportRepository monthlyReportRepository,
                                AiConversationRepository conversationRepository,
                                AiMessageRepository messageRepository,
                                NotificationRepository notificationRepository,
                                AuditLogRepository auditLogRepository,
                                AuditLogService auditLogService) {
        this.userAccountRepository = userAccountRepository;
        this.profileRepository = profileRepository;
        this.attributeRepository = attributeRepository;
        this.xpRepository = xpRepository;
        this.missionRepository = missionRepository;
        this.completionRepository = completionRepository;
        this.achievementRepository = achievementRepository;
        this.skillRepository = skillRepository;
        this.workoutRepository = workoutRepository;
        this.dailyLogRepository = dailyLogRepository;
        this.weeklyReportRepository = weeklyReportRepository;
        this.monthlyReportRepository = monthlyReportRepository;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.notificationRepository = notificationRepository;
        this.auditLogRepository = auditLogRepository;
        this.auditLogService = auditLogService;
    }

    public Map<String, Object> exportUserData(String userId) {
        auditLogService.record(userId, "DATA_EXPORT", "all_collections", userId,
                "Player exported complete personal RPG archive");

        UserAccount user = userAccountRepository.findById(userId).orElse(null);
        Map<String, Object> safeAccount = new LinkedHashMap<>();
        if (user != null) {
            safeAccount.put("id", user.getId());
            safeAccount.put("email", user.getEmail());
            safeAccount.put("role", user.getRole());
            safeAccount.put("onboardingCompleted", user.isOnboardingCompleted());
            safeAccount.put("notificationPreferences", user.getNotificationPreferences());
            safeAccount.put("createdAt", user.getCreatedAt());
        }

        Map<String, Object> export = new LinkedHashMap<>();
        export.put("exportedAt", Instant.now());
        export.put("account", safeAccount);
        export.put("playerProfile", profileRepository.findByUserId(userId).orElse(null));
        export.put("attributes", attributeRepository.findByUserIdOrderByAttributeKeyAsc(userId));
        export.put("xpTransactions", xpRepository.findByUserIdOrderByCompletionTimestampDesc(userId));
        export.put("missions", missionRepository.findByUserId(userId));
        export.put("missionCompletions", completionRepository.findByUserIdOrderByCompletedAtDesc(userId));
        export.put("achievements", achievementRepository.findByUserIdOrderByUnlockedAtDesc(userId));
        export.put("skills", skillRepository.findByUserId(userId));
        export.put("workouts", workoutRepository.findByUserIdAndRecordTypeOrderByCreatedAtDesc(userId, "WORKOUT_MISSION"));
        export.put("fitnessReadiness", workoutRepository.findFirstByUserIdAndRecordTypeOrderByCreatedAtDesc(userId, "READINESS_PROFILE").orElse(null));
        export.put("dailyLogs", dailyLogRepository.findByUserIdOrderByLogDateDesc(userId));
        export.put("weeklyReports", weeklyReportRepository.findByUserIdOrderByWeekStartDateDesc(userId));
        export.put("monthlyReports", monthlyReportRepository.findByUserIdOrderByMonthKeyDesc(userId));
        export.put("aiConversations", conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId));
        export.put("aiMessages", messageRepository.findByUserIdOrderByCreatedAtDesc(userId));
        export.put("notifications", notificationRepository.findByUserIdOrderByCreatedAtDesc(userId));
        export.put("auditLogs", auditLogRepository.findByUserIdOrderByCreatedAtDesc(userId));
        return export;
    }

    public Page<AuditLog> getAuditLogs(String userId, int page, int size) {
        return auditLogRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size));
    }
}
