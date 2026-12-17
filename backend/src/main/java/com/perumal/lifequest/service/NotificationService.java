package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.NotificationRecord;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.repository.NotificationRepository;
import com.perumal.lifequest.repository.UserAccountRepository;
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

    public NotificationService(NotificationRepository notificationRepository,
                               UserAccountRepository userAccountRepository) {
        this.notificationRepository = notificationRepository;
        this.userAccountRepository = userAccountRepository;
    }

    public void notifyIfEnabled(String userId, Enums.NotificationType type, String title, String message, String actionRoute) {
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
    }

    private boolean isTypeEnabled(UserAccount.NotificationPreferences prefs, Enums.NotificationType type) {
        return switch (type) {
            case DAILY_REMINDER -> prefs.isDailyReminders();
            case MISSION_DEADLINE -> prefs.isMissionDeadlines();
            case STREAK_REMINDER -> prefs.isStreakAlerts();
            case WEEKLY_REPORT -> prefs.isWeeklyReports();
            case LEVEL_UP -> prefs.isLevelUpEvents();
            case ACHIEVEMENT_UNLOCK -> prefs.isAchievementUnlocks();
            case WORKOUT_REMINDER -> prefs.isWorkoutReminders();
        };
    }

    public Map<String, Object> listForUser(String userId) {
        List<NotificationRecord> items = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        long unread = notificationRepository.countByUserIdAndReadFalse(userId);
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "User not found"));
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
}
