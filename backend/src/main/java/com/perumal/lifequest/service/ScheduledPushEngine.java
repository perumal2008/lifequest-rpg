package com.perumal.lifequest.service;

import com.perumal.lifequest.model.*;
import com.perumal.lifequest.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ScheduledPushEngine {

    private static final Logger log = LoggerFactory.getLogger(ScheduledPushEngine.class);
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final PushSubscriptionRepository subscriptionRepository;
    private final PersonalScheduleRepository personalScheduleRepository;
    private final ScheduleActivityRepository activityRepository;
    private final ScheduleCompletionRepository completionRepository;
    private final UserAccountRepository userAccountRepository;
    private final WebPushService webPushService;
    private final NotificationService notificationService;

    public ScheduledPushEngine(PushSubscriptionRepository subscriptionRepository,
                               PersonalScheduleRepository personalScheduleRepository,
                               ScheduleActivityRepository activityRepository,
                               ScheduleCompletionRepository completionRepository,
                               UserAccountRepository userAccountRepository,
                               WebPushService webPushService,
                               NotificationService notificationService) {
        this.subscriptionRepository = subscriptionRepository;
        this.personalScheduleRepository = personalScheduleRepository;
        this.activityRepository = activityRepository;
        this.completionRepository = completionRepository;
        this.userAccountRepository = userAccountRepository;
        this.webPushService = webPushService;
        this.notificationService = notificationService;
    }

    @Scheduled(fixedDelayString = "${app.webpush.schedule-poll-ms:60000}")
    public void dispatchDueScheduleReminders() {
        if (!webPushService.isConfigured()) {
            return;
        }
        List<PushSubscriptionRecord> activeSubs = subscriptionRepository.findByActiveTrue();
        if (activeSubs.isEmpty()) {
            return;
        }
        Set<String> userIds = new HashSet<>();
        for (PushSubscriptionRecord sub : activeSubs) {
            if (sub.getUserId() != null) {
                userIds.add(sub.getUserId());
            }
        }
        Instant now = Instant.now();
        for (String userId : userIds) {
            try {
                processUserSchedule(userId, now);
            } catch (Exception ex) {
                log.warn("Scheduled push evaluation failed for user {}: {}", userId, ex.getMessage());
            }
        }
    }

    public void processUserSchedule(String userId, Instant now) {
        UserAccount user = userAccountRepository.findById(userId).orElse(null);
        if (user == null) return;

        UserAccount.NotificationPreferences prefs = user.getNotificationPreferences();
        if (prefs != null && !prefs.isScheduleRemindersEnabled()) {
            return;
        }

        PersonalSchedule schedule = personalScheduleRepository.findByUserId(userId).orElse(null);
        if (schedule == null || schedule.isPaused()) {
            return;
        }

        String tz = schedule.getTimezone() != null && !schedule.getTimezone().isBlank()
                ? schedule.getTimezone()
                : (prefs != null && prefs.getTimezone() != null ? prefs.getTimezone() : "Asia/Kolkata");
        ZoneId zone;
        try {
            zone = ZoneId.of(tz);
        } catch (Exception e) {
            zone = ZoneId.of("Asia/Kolkata");
        }

        ZonedDateTime localNow = now.atZone(zone);
        String todayDate = localNow.toLocalDate().toString();
        DayOfWeek dow = localNow.getDayOfWeek();
        String dayGroup = dow == DayOfWeek.SATURDAY ? "SATURDAY" : dow == DayOfWeek.SUNDAY ? "SUNDAY" : "WEEKDAY";

        List<ScheduleActivity> activities = activityRepository.findByUserIdAndDayGroupOrderByStartTimeAsc(userId, dayGroup);
        if (activities.isEmpty()) return;

        Set<String> completedIds = new HashSet<>();
        for (ScheduleCompletion c : completionRepository.findByUserIdAndOccurrenceDate(userId, todayDate)) {
            if ("COMPLETED".equalsIgnoreCase(c.getStatus())) {
                completedIds.add(c.getActivityId());
            }
        }

        int currentMinutes = localNow.getHour() * 60 + localNow.getMinute();

        for (ScheduleActivity act : activities) {
            if (!act.isEnabled() || !act.isNotificationEnabled() || act.getStartTime() == null) continue;
            if (completedIds.contains(act.getId())) continue;

            LocalTime start;
            try {
                start = LocalTime.parse(act.getStartTime(), HH_MM);
            } catch (Exception e) {
                continue;
            }
            int triggerMinutes = Math.floorMod(start.getHour() * 60 + start.getMinute() + act.getReminderOffsetMinutes(), 1440);
            int diff = currentMinutes - triggerMinutes;
            // Trigger within [0..2] minute window; idempotencyKey guarantees no duplicate after Render restarts
            if (diff >= 0 && diff <= 2) {
                String idempotencyKey = "schedule:" + userId + ":" + todayDate + ":" + act.getId();
                String title = act.getNotificationTitle() != null && !act.getNotificationTitle().isBlank()
                        ? act.getNotificationTitle()
                        : ("LIFEQUEST SYSTEM — " + act.getTitle());
                String body = act.getNotificationMessage() != null && !act.getNotificationMessage().isBlank()
                        ? act.getNotificationMessage()
                        : ("Your scheduled quest \"" + act.getTitle() + "\" starts now, Hunter!");

                notificationService.notifyIfEnabledWithPush(
                        userId,
                        Enums.NotificationType.SCHEDULE_REMINDER,
                        title,
                        body,
                        "/schedule",
                        idempotencyKey
                );
            }
        }
    }
}
