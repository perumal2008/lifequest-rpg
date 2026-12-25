package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.NotificationRecord;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.repository.NotificationRepository;
import com.perumal.lifequest.repository.UserAccountRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserAccountRepository userAccountRepository;
    private final MongoTemplate mongoTemplate;
    private final WebPushService webPushService;

    public NotificationService(NotificationRepository notificationRepository,
                               UserAccountRepository userAccountRepository,
                               MongoTemplate mongoTemplate,
                               WebPushService webPushService) {
        this.notificationRepository = notificationRepository;
        this.userAccountRepository = userAccountRepository;
        this.mongoTemplate = mongoTemplate;
        this.webPushService = webPushService;
    }

    public void notifyIfEnabled(String userId, Enums.NotificationType type, String title, String message, String actionRoute) {
        notifyIfEnabledWithPush(userId, type, title, message, actionRoute, null);
    }

    public void notifyIfEnabledWithPush(String userId, Enums.NotificationType type, String title,
                                        String message, String actionRoute, String idempotencyKey) {
        UserAccount user = userAccountRepository.findById(userId).orElse(null);
        if (user != null) {
            UserAccount.NotificationPreferences prefs = user.getNotificationPreferences();
            if (prefs != null && !isTypeEnabled(prefs, type)) {
                return;
            }
        }
        NotificationRecord record = new NotificationRecord();
        record.setUserId(userId);
        record.setType(type);
        record.setTitle(title);
        record.setMessage(message);
        record.setRead(false);
        record.setActionRoute(actionRoute);
        record.setCreatedAt(Instant.now());
        notificationRepository.save(record);

        if (webPushService != null && webPushService.isConfigured()) {
            webPushService.sendToUser(
                    userId,
                    title,
                    message,
                    actionRoute,
                    type.name(),
                    idempotencyKey,
                    false
            );
        }
    }

    private boolean isTypeEnabled(UserAccount.NotificationPreferences prefs, Enums.NotificationType type) {
        return switch (type) {
            case DAILY_REMINDER -> prefs.isDailyReminders();
            case MISSION_DEADLINE -> prefs.isMissionDeadlines();
            case STREAK_REMINDER -> prefs.isStreakAlerts();
            case WEEKLY_REPORT -> prefs.isWeeklyReports() || prefs.isAiMentorRemindersEnabled();
            case LEVEL_UP -> prefs.isLevelUpEvents();
            case ACHIEVEMENT_UNLOCK -> prefs.isAchievementUnlocks();
            case WORKOUT_REMINDER -> prefs.isWorkoutReminders();
            case SCHEDULE_REMINDER -> prefs.isScheduleRemindersEnabled() && prefs.isDailyReminders();
            case BOSS_DEFEATED -> prefs.isAchievementUnlocks();
            case WEEKLY_CHALLENGE -> prefs.isWeeklyReports();
        };
    }

    public Map<String, Object> listForUser(String userId) {
        Query q = new Query(Criteria.where("userId").is(userId))
                .with(Sort.by(Sort.Direction.DESC, "createdAt"))
                .limit(50);
        List<NotificationRecord> items = mongoTemplate.find(q, NotificationRecord.class);
        long unread = notificationRepository.countByUserIdAndReadFalse(userId);
        Query uq = new Query(Criteria.where("_id").is(userId));
        uq.fields().include("notificationPreferences");
        UserAccount user = mongoTemplate.findOne(uq, UserAccount.class);
        if (user == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "User not found");
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("items", items);
        res.put("unreadCount", unread);
        res.put("preferences", user.getNotificationPreferences());
        return res;
    }

    public NotificationRecord markRead(String userId, String notificationId) {
        NotificationRecord record = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Notification not found"));
        record.setRead(true);
        return notificationRepository.save(record);
    }

    public void markAllRead(String userId) {
        List<NotificationRecord> items = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        items.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(items);
    }

    public UserAccount.NotificationPreferences updatePreferences(String userId, UserAccount.NotificationPreferences updated) {
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "User not found"));
        user.setNotificationPreferences(updated);
        user.setUpdatedAt(Instant.now());
        userAccountRepository.save(user);
        return user.getNotificationPreferences();
    }

    public UserAccount.NotificationPreferences patchPreferences(String userId, Map<String, Object> patch) {
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "User not found"));
        UserAccount.NotificationPreferences prefs = user.getNotificationPreferences();
        if (prefs == null) {
            prefs = new UserAccount.NotificationPreferences();
        }
        if (patch.containsKey("permissionGranted")) prefs.setPermissionGranted(Boolean.TRUE.equals(patch.get("permissionGranted")));
        if (patch.containsKey("dailyReminders")) prefs.setDailyReminders(Boolean.TRUE.equals(patch.get("dailyReminders")));
        if (patch.containsKey("missionDeadlines")) prefs.setMissionDeadlines(Boolean.TRUE.equals(patch.get("missionDeadlines")));
        if (patch.containsKey("streakAlerts")) prefs.setStreakAlerts(Boolean.TRUE.equals(patch.get("streakAlerts")));
        if (patch.containsKey("weeklyReports")) prefs.setWeeklyReports(Boolean.TRUE.equals(patch.get("weeklyReports")));
        if (patch.containsKey("levelUpEvents")) prefs.setLevelUpEvents(Boolean.TRUE.equals(patch.get("levelUpEvents")));
        if (patch.containsKey("achievementUnlocks")) prefs.setAchievementUnlocks(Boolean.TRUE.equals(patch.get("achievementUnlocks")));
        if (patch.containsKey("workoutReminders")) prefs.setWorkoutReminders(Boolean.TRUE.equals(patch.get("workoutReminders")));
        if (patch.containsKey("scheduleRemindersEnabled")) prefs.setScheduleRemindersEnabled(Boolean.TRUE.equals(patch.get("scheduleRemindersEnabled")));
        if (patch.containsKey("examPrepRemindersEnabled")) prefs.setExamPrepRemindersEnabled(Boolean.TRUE.equals(patch.get("examPrepRemindersEnabled")));
        if (patch.containsKey("aiMentorRemindersEnabled")) prefs.setAiMentorRemindersEnabled(Boolean.TRUE.equals(patch.get("aiMentorRemindersEnabled")));
        if (patch.containsKey("quietHoursEnabled")) prefs.setQuietHoursEnabled(Boolean.TRUE.equals(patch.get("quietHoursEnabled")));
        if (patch.get("quietHoursStart") instanceof String s && !s.isBlank()) prefs.setQuietHoursStart(s.trim());
        if (patch.get("quietHoursEnd") instanceof String s && !s.isBlank()) prefs.setQuietHoursEnd(s.trim());
        if (patch.get("timezone") instanceof String s && !s.isBlank()) prefs.setTimezone(s.trim());
        if (patch.get("dailyReminderTime") instanceof String s && !s.isBlank()) prefs.setDailyReminderTime(s.trim());

        user.setNotificationPreferences(prefs);
        user.setUpdatedAt(Instant.now());
        userAccountRepository.save(user);
        return prefs;
    }
}
