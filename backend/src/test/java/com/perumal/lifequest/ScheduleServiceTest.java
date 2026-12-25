package com.perumal.lifequest;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.dto.AuthDtos;
import com.perumal.lifequest.model.DailyReview;
import com.perumal.lifequest.model.ScheduleActivity;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.model.PersonalSchedule;
import com.perumal.lifequest.service.AuthService;
import com.perumal.lifequest.service.PlayerProfileService;
import com.perumal.lifequest.service.ScheduleService;
import com.perumal.lifequest.service.XpLedgerService;
import com.perumal.lifequest.repository.ScheduleActivityRepository;
import com.perumal.lifequest.repository.PersonalScheduleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class ScheduleServiceTest {

    @Autowired private ScheduleService scheduleService;
    @Autowired private AuthService authService;
    @Autowired private PlayerProfileService profileService;
    @Autowired private XpLedgerService xpLedgerService;
    @Autowired private MongoTemplate mongoTemplate;
    @Autowired private ScheduleActivityRepository activityRepository;
    @Autowired private PersonalScheduleRepository scheduleRepository;

    @BeforeEach
    void resetTestDb() {
        mongoTemplate.getDb().drop();
    }

    @Test
    @SuppressWarnings("unchecked")
    void personalSchedule_v2_enforcesOwnerIsolation_allThreeDayGroups_idempotentXp_andEditing() throws Exception {
        // 1. Register owner with mixed-case email & whitespace -> normalized to perumal192008@gmail.com
        AuthDtos.AuthResponse owner = authService.register(new AuthDtos.RegisterRequest(
                "Perumal", "  Perumal192008@Gmail.COM  ", "StrongPass!2026"));
        AuthDtos.AuthResponse other = authService.register(new AuthDtos.RegisterRequest(
                "Other Player", "other@example.com", "StrongPass!2026"));

        String ownerId = owner.userId();
        String otherId = other.userId();

        // 2. MONDAY-FRIDAY: 12 clean non-overlapping blocks + 6h sleep notice
        Map<String, Object> wd = scheduleService.getScheduleView(ownerId, "2026-12-21", "WEEKDAY");
        assertEquals(true, wd.get("isPersonalDefaultAccount"));
        assertEquals("Asia/Kolkata", wd.get("timezone"));
        assertEquals(6.0, wd.get("sleepDurationHours"));
        assertNotNull(wd.get("sleepHealthNotice"));
        assertTrue(((List<?>) wd.get("overlapWarnings")).isEmpty(), "Mon-Fri must have ZERO overlaps");

        List<ScheduleActivity> acts = (List<ScheduleActivity>) wd.get("activities");
        assertEquals(12, acts.size());
        assertEquals("04:00", acts.get(0).getStartTime());
        assertEquals("04:30", acts.get(0).getEndTime());
        assertEquals("Wake up and fresh up", acts.get(0).getTitle());
        int freeQuestMinutes = scheduleService.getLargestFreeQuestWindowMinutes(ownerId, "WEEKDAY");
        assertTrue(freeQuestMinutes >= 30 && freeQuestMinutes <= 120);

        ScheduleActivity med = acts.stream().filter(a -> "MEDITATION".equals(a.getCategory())).findFirst().orElseThrow();
        ScheduleActivity learn = acts.stream().filter(a -> "LEARNING".equals(a.getCategory())).findFirst().orElseThrow();
        ScheduleActivity gov = acts.stream().filter(a -> "GOV_PREP".equals(a.getCategory())).findFirst().orElseThrow();
        assertEquals(3L, med.getXpReward());
        assertEquals(6, med.getChecklistSteps().size());
        assertEquals(4, learn.getSubItems().size());
        assertEquals(10L, gov.getXpReward());
        assertEquals(6, gov.getChecklistSteps().size());
        assertTrue(acts.stream().allMatch(ScheduleActivity::isNotificationEnabled), "Every enabled default activity must have a start notification");

        // 3. Another account gets empty independent timetable and is blocked from restore-defaults (403)
        Map<String, Object> otherWd = scheduleService.getScheduleView(otherId, "2026-12-21", "WEEKDAY");
        assertEquals(false, otherWd.get("isPersonalDefaultAccount"));
        assertTrue(((List<?>) otherWd.get("activities")).isEmpty());
        BusinessException forbidden = assertThrows(BusinessException.class, () -> scheduleService.restoreDefaults(otherId, true));
        assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatus());

        // 4. SATURDAY: 12 clean non-overlapping blocks (NOT blank!), flexible 07:00-17:00 + 18:00-21:30 pharmacy
        Map<String, Object> sat = scheduleService.getScheduleView(ownerId, "2026-12-26", "SATURDAY");
        List<ScheduleActivity> satActs = (List<ScheduleActivity>) sat.get("activities");
        assertEquals(12, satActs.size());
        assertTrue(((List<?>) sat.get("overlapWarnings")).isEmpty(), "Saturday must have ZERO overlaps");
        assertTrue(satActs.stream().noneMatch(a -> "COLLEGE".equals(a.getCategory())));
        ScheduleActivity flex = satActs.stream().filter(a -> "FLEXIBLE_DEV".equals(a.getCategory())).findFirst().orElseThrow();
        assertEquals("07:00", flex.getStartTime());
        assertEquals("17:00", flex.getEndTime());
        assertEquals(10, flex.getChecklistSteps().size());
        assertTrue(satActs.stream().anyMatch(a -> "PHARMACY_WORK".equals(a.getCategory()) && "18:00".equals(a.getStartTime()) && "21:30".equals(a.getEndTime())));

        // 5. SUNDAY: 10 clean non-overlapping blocks, NO college, NO 18:00-21:30 shift
        Map<String, Object> sun = scheduleService.getScheduleView(ownerId, "2026-12-27", "SUNDAY");
        List<ScheduleActivity> sunActs = (List<ScheduleActivity>) sun.get("activities");
        assertEquals(10, sunActs.size());
        assertTrue(((List<?>) sun.get("overlapWarnings")).isEmpty(), "Sunday must have ZERO overlaps");
        assertTrue(sunActs.stream().noneMatch(a -> "COLLEGE".equals(a.getCategory())));
        assertTrue(sunActs.stream().noneMatch(a -> "PHARMACY_WORK".equals(a.getCategory()) && "18:00".equals(a.getStartTime())));
        ScheduleActivity sunWork = sunActs.stream().filter(a -> "PHARMACY_WORK".equals(a.getCategory())).findFirst().orElseThrow();
        assertEquals("08:00", sunWork.getStartTime());
        assertEquals("19:00", sunWork.getEndTime());
        assertEquals(5L, sunWork.getXpReward());
        assertTrue(sunWork.isEndNotificationEnabled());
        assertTrue(sunActs.stream().anyMatch(a -> "06:40".equals(a.getStartTime()) && "08:00".equals(a.getEndTime())));
        assertTrue(sunActs.stream().anyMatch(a -> "19:00".equals(a.getStartTime()) && "22:00".equals(a.getEndTime())));

        // 6. Starting awards 0 XP; Level 1 earns XP; 5x concurrent completion awards exactly once
        scheduleService.startActivity(ownerId, med.getId(), "2026-12-21");
        assertEquals(0L, profileService.getStats(ownerId).get("totalXp"));

        ExecutorService pool = Executors.newFixedThreadPool(5);
        CountDownLatch ready = new CountDownLatch(5);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger okCount = new AtomicInteger();
        AtomicInteger conflictCount = new AtomicInteger();
        List<Throwable> unexpected = new CopyOnWriteArrayList<>();

        for (int i = 0; i < 5; i++) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    go.await();
                    scheduleService.completeActivity(ownerId, med.getId(), Map.of(
                            "date", "2026-12-21",
                            "notes", "Calm 10-minute focus session"
                    ));
                    okCount.incrementAndGet();
                } catch (BusinessException be) {
                    if (be.getStatus() == HttpStatus.CONFLICT) conflictCount.incrementAndGet();
                    else unexpected.add(be);
                } catch (Throwable t) {
                    unexpected.add(t);
                }
            });
        }
        ready.await();
        go.countDown();
        pool.shutdown();
        while (!pool.isTerminated()) Thread.sleep(20);

        assertTrue(unexpected.isEmpty(), "Unexpected errors: " + unexpected);
        assertEquals(1, okCount.get());
        assertEquals(4, conflictCount.get());
        assertEquals(3L, profileService.getStats(ownerId).get("totalXp"));
        assertEquals(1, profileService.getStats(ownerId).get("level"));

        // 7. Sub-item completion (+3 XP once, duplicate blocked)
        Map<String, Object> sub = scheduleService.completeActivity(ownerId, learn.getId(), Map.of(
                "date", "2026-12-21",
                "subKey", "podcast",
                "notes", "Listened to polity podcast"
        ));
        assertEquals(3L, sub.get("xpAwarded"));
        assertThrows(BusinessException.class, () -> scheduleService.completeActivity(ownerId, learn.getId(), Map.of(
                "date", "2026-12-21",
                "subKey", "podcast"
        )));

        // 8. Skip Gov Prep -> 0 XP; Pause/disable activity prevents completion
        scheduleService.skipActivity(ownerId, gov.getId(), "2026-12-21", "Class quiz");
        assertEquals(6L, profileService.getStats(ownerId).get("totalXp"));
        ScheduleActivity wake = acts.get(0);
        scheduleService.updateActivity(ownerId, wake.getId(), Map.of("enabled", false, "notificationEnabled", false));
        assertThrows(BusinessException.class, () -> scheduleService.completeActivity(ownerId, wake.getId(), Map.of("date", "2026-12-21")));

        // 9. Flexible slot inside College hours produces overlap warning & reschedules cleanly
        Map<String, Object> created = scheduleService.createActivity(ownerId, Map.of(
                "dayGroup", "WEEKDAY",
                "title", "YouTube Script Writing",
                "category", "YOUTUBE",
                "startTime", "12:00",
                "endTime", "12:45",
                "xpReward", 5,
                "flexibleSlot", true
        ));
        assertFalse(((List<?>) created.get("overlapWarnings")).isEmpty());
        ScheduleActivity yt = (ScheduleActivity) created.get("activity");
        Map<String, Object> moved = scheduleService.rescheduleActivity(ownerId, yt.getId(), Map.of(
                "dayGroup", "SATURDAY",
                "startTime", "10:00",
                "endTime", "10:45",
                "date", "2026-12-21"
        ));
        assertEquals("SATURDAY", ((ScheduleActivity) moved.get("activity")).getDayGroup());

        // 10. Restore defaults requires confirmation & preserves custom activities
        BusinessException needsConfirm = assertThrows(BusinessException.class, () -> scheduleService.restoreDefaults(ownerId, false));
        assertEquals(HttpStatus.BAD_REQUEST, needsConfirm.getStatus());
        Map<String, Object> restoredSat = scheduleService.restoreDefaults(ownerId, true);
        assertEquals("WEEKDAY", restoredSat.get("dayGroup"));
        List<ScheduleActivity> satAfterRestore = (List<ScheduleActivity>) scheduleService.getScheduleView(ownerId, "2026-12-26", "SATURDAY").get("activities");
        assertTrue(satAfterRestore.stream().anyMatch(a -> "YouTube Script Writing".equals(a.getTitle())),
                "Custom activity must be preserved when restoring defaults");

        // 11. Focus session (+2 XP), Daily Review, Distraction, Weekly Progress & centralized XP ledger verification
        Map<String, Object> foc = scheduleService.saveFocusSession(ownerId, Map.of(
                "sessionDate", "2026-12-21",
                "mode", "POMODORO_25",
                "plannedMinutes", 25,
                "actualMinutes", 25,
                "status", "COMPLETED",
                "topic", "Polity Articles 12-35",
                "notes", "Summarized Fundamental Rights cleanly"
        ));
        assertEquals(2L, foc.get("xpAwarded"));
        assertEquals(8L, profileService.getStats(ownerId).get("totalXp"));

        List<XpTransaction> txs = xpLedgerService.getHistory(ownerId, 0, 20).getContent();
        assertEquals(3, txs.size());
        assertEquals(8L, txs.stream().mapToLong(XpTransaction::getXpAmount).sum());
        assertTrue(txs.stream().allMatch(t -> "SCHEDULE_QUEST".equals(t.getActivityCategory().name())));

        scheduleService.saveReview(ownerId, Map.of(
                "reviewDate", "2026-12-21",
                "topThree", Map.of("govExamTask", "Polity", "govDone", true),
                "completedSummary", "Meditation, podcast, focus block",
                "learnedSummary", "Fundamental Rights"
        ));
        DailyReview dr = scheduleService.addDistraction(ownerId, Map.of(
                "reviewDate", "2026-12-21",
                "type", "PHONE",
                "minutes", 10,
                "note", "WhatsApp check"
        ));
        assertEquals(1, dr.getDistractions().size());

        Map<String, Object> weekly = scheduleService.getWeeklyProgress(ownerId, "2026-12-21");
        assertEquals(8L, weekly.get("xpEarned"));
        assertEquals(1, weekly.get("focusSessions"));
        assertEquals(1L, weekly.get("skippedOrMissed"));
        assertEquals(1L, weekly.get("rescheduledCount"));
        assertEquals(1L, weekly.get("reviewsSubmitted"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void scheduleXpPolicyCleansLegacyRestRewardsAndBlocksRewardsOnAllDayGroups() {
        AuthDtos.AuthResponse owner = authService.register(new AuthDtos.RegisterRequest(
                "Schedule Player", "Perumal192008@Gmail.COM", "StrongPass!2026"));
        String ownerId = owner.userId();

        Map<String, Object> weekday = scheduleService.getScheduleView(ownerId, "2026-12-21", "WEEKDAY");
        Map<String, Object> saturday = scheduleService.getScheduleView(ownerId, "2026-12-26", "SATURDAY");
        Map<String, Object> sunday = scheduleService.getScheduleView(ownerId, "2026-12-27", "SUNDAY");

        List<ScheduleActivity> weekdayActivities = (List<ScheduleActivity>) weekday.get("activities");
        ScheduleActivity oldBreak = weekdayActivities.stream()
                .filter(activity -> "BREAK".equals(activity.getCategory())).findFirst().orElseThrow();
        oldBreak.setXpReward(40L);
        activityRepository.save(oldBreak);
        ScheduleActivity learningBlock = weekdayActivities.stream()
                .filter(activity -> "LEARNING".equals(activity.getCategory())).findFirst().orElseThrow();
        learningBlock.getSubItems().stream().filter(sub -> "BREAK".equals(sub.getCategory()))
                .findFirst().orElseThrow().setXpReward(20L);
        activityRepository.save(learningBlock);
        PersonalSchedule schedule = scheduleRepository.findByUserId(ownerId).orElseThrow();
        schedule.setXpRewardPolicyVersion(0);
        scheduleRepository.save(schedule);

        weekday = scheduleService.getScheduleView(ownerId, "2026-12-21", "WEEKDAY");
        weekdayActivities = (List<ScheduleActivity>) weekday.get("activities");
        List<ScheduleActivity> saturdayActivities = (List<ScheduleActivity>) saturday.get("activities");
        List<ScheduleActivity> sundayActivities = (List<ScheduleActivity>) sunday.get("activities");

        for (List<ScheduleActivity> activities : List.of(weekdayActivities, saturdayActivities, sundayActivities)) {
            assertTrue(activities.stream()
                    .filter(activity -> Set.of("BREAK", "REST", "SLEEP", "TRANSITION", "WAKE_UP").contains(activity.getCategory()))
                    .allMatch(activity -> activity.getXpReward() == 0L));
        }
        ScheduleActivity normalizedBreak = weekdayActivities.stream()
                .filter(activity -> "BREAK".equals(activity.getCategory())).findFirst().orElseThrow();
        assertEquals(0L, normalizedBreak.getXpReward());
        ScheduleActivity normalizedLearning = weekdayActivities.stream()
                .filter(activity -> "LEARNING".equals(activity.getCategory())).findFirst().orElseThrow();
        assertEquals(0L, normalizedLearning.getSubItems().stream()
                .filter(sub -> "BREAK".equals(sub.getCategory())).findFirst().orElseThrow().getXpReward());
        assertEquals(0L, activityRepository.findById(oldBreak.getId()).orElseThrow().getXpReward(),
                "The saved schedule activity must be normalized without touching its completion history");
        assertEquals(5L, sundayActivities.stream()
                .filter(activity -> "PHARMACY_WORK".equals(activity.getCategory()))
                .findFirst().orElseThrow().getXpReward());

        Map<String, Object> created = scheduleService.createActivity(ownerId, Map.of(
                "dayGroup", "WEEKDAY",
                "title", "Meal and recovery",
                "category", "REST",
                "startTime", "12:00",
                "endTime", "12:30",
                "xpReward", 25,
                "subItems", List.of(Map.of(
                        "key", "workout",
                        "title", "Workout",
                        "category", "WORKOUT",
                        "durationMinutes", 20,
                        "xpReward", 8
                ))
        ));
        ScheduleActivity rest = (ScheduleActivity) created.get("activity");
        assertEquals(0L, rest.getXpReward());
        assertEquals(0L, rest.getSubItems().get(0).getXpReward());

        Map<String, Object> completed = scheduleService.completeActivity(ownerId, normalizedBreak.getId(),
                Map.of("date", "2026-12-21"));
        assertEquals(0L, completed.get("xpAwarded"));
        assertEquals(0L, profileService.getStats(ownerId).get("totalXp"));
    }

    @Test
    void productiveScheduleCompletionRequiresEvidenceBeforeMarkingComplete() {
        AuthDtos.AuthResponse owner = authService.register(new AuthDtos.RegisterRequest(
                "Evidence Player", "Perumal192008@Gmail.COM", "StrongPass!2026"));
        Map<String, Object> view = scheduleService.getScheduleView(owner.userId(), "2026-12-21", "WEEKDAY");
        @SuppressWarnings("unchecked")
        List<ScheduleActivity> activities = (List<ScheduleActivity>) view.get("activities");
        ScheduleActivity meditation = activities.stream()
                .filter(activity -> "MEDITATION".equals(activity.getCategory())).findFirst().orElseThrow();

        BusinessException error = assertThrows(BusinessException.class, () -> scheduleService.completeActivity(
                owner.userId(), meditation.getId(), Map.of("date", "2026-12-21", "notes", "done")));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        assertEquals(0L, profileService.getStats(owner.userId()).get("totalXp"));
        Map<String, Object> completed = scheduleService.completeActivity(owner.userId(), meditation.getId(),
                Map.of("date", "2026-12-21", "notes", "Completed mindful focus practice"));
        assertEquals(3L, completed.get("xpAwarded"));
    }
}
