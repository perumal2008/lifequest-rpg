package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.model.DailyReview;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.FocusSession;
import com.perumal.lifequest.model.NotificationPreference;
import com.perumal.lifequest.model.PersonalSchedule;
import com.perumal.lifequest.model.PhysicalProgressState;
import com.perumal.lifequest.model.ScheduleActivity;
import com.perumal.lifequest.model.ScheduleCompletion;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.repository.DailyReviewRepository;
import com.perumal.lifequest.repository.FocusSessionRepository;
import com.perumal.lifequest.repository.NotificationPreferenceRepository;
import com.perumal.lifequest.repository.PersonalScheduleRepository;
import com.perumal.lifequest.repository.PhysicalProgressStateRepository;
import com.perumal.lifequest.repository.ScheduleActivityRepository;
import com.perumal.lifequest.repository.ScheduleCompletionRepository;
import com.perumal.lifequest.repository.UserAccountRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class ScheduleService {

    public static final String PERSONAL_SCHEDULE_EMAIL = "perumal192008@gmail.com";
    public static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final Set<String> VALID_DAY_GROUPS = Set.of("WEEKDAY", "SATURDAY", "SUNDAY");
    private static final int XP_REWARD_POLICY_VERSION = 1;
    private static final Set<String> NO_XP_CATEGORIES = Set.of(
            "BREAK", "REST", "SLEEP", "TRANSITION", "MEAL_HYDRATION",
            "WAKE_UP", "FRESH_UP", "TRAVEL", "COMMUTE", "WAITING",
            "HYDRATION", "MEAL", "SNACK", "FREE_TIME", "RECOVERY",
            "COLLEGE", "FLEXIBLE_DEV", "COLLEGE_FREE_SLOT", "CUSTOM"
    );
    private static final Set<String> XP_ELIGIBLE_CATEGORIES = Set.of(
            "MEDITATION", "READING", "PODCAST", "GOV_PREP", "WORKOUT",
            "COLLEGE_STUDY", "COLLEGE_WRITING", "YOUTUBE", "LEARNING",
            "TECHNICAL_LEARNING", "PROGRAMMING", "CYBERSECURITY", "APTITUDE",
            "PERSONAL_DEVELOPMENT", "SKILL_DEVELOPMENT", "PHARMACY_WORK", "REVISION"
    );
    private static final Pattern NO_XP_TITLE = Pattern.compile(
            "(?i)^(?:wake(?:\\s+up)?|fresh(?:en(?:\\s+up|ing)?)?|bath(?:ing)?|get(?:ting)?\\s+ready|" +
                    "short\\s+break|long\\s+break|break|rest|sleep|nap|meal|snack|hydration|water|" +
                    "travel|commut(?:e|ing)|waiting|transition|recovery|general\\s+free\\s+time|free\\s+time)(?:\\b|\\s|$)"
    );

    private final PersonalScheduleRepository scheduleRepository;
    private final PhysicalProgressStateRepository physicalProgressStateRepository;
    private final ScheduleActivityRepository activityRepository;
    private final ScheduleCompletionRepository completionRepository;
    private final DailyReviewRepository reviewRepository;
    private final FocusSessionRepository focusRepository;
    private final NotificationPreferenceRepository notifPrefRepository;
    private final UserAccountRepository userRepository;
    private final XpLedgerService xpLedgerService;
    private final PlayerProfileService playerProfileService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final MongoTemplate mongoTemplate;

    public ScheduleService(PersonalScheduleRepository scheduleRepository,
                           PhysicalProgressStateRepository physicalProgressStateRepository,
                           ScheduleActivityRepository activityRepository,
                           ScheduleCompletionRepository completionRepository,
                           DailyReviewRepository reviewRepository,
                           FocusSessionRepository focusRepository,
                           NotificationPreferenceRepository notifPrefRepository,
                           UserAccountRepository userRepository,
                           XpLedgerService xpLedgerService,
                           PlayerProfileService playerProfileService,
                           NotificationService notificationService,
                           AuditLogService auditLogService,
                           MongoTemplate mongoTemplate) {
        this.scheduleRepository = scheduleRepository;
        this.physicalProgressStateRepository = physicalProgressStateRepository;
        this.activityRepository = activityRepository;
        this.completionRepository = completionRepository;
        this.reviewRepository = reviewRepository;
        this.focusRepository = focusRepository;
        this.notifPrefRepository = notifPrefRepository;
        this.userRepository = userRepository;
        this.xpLedgerService = xpLedgerService;
        this.playerProfileService = playerProfileService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.mongoTemplate = mongoTemplate;
    }

    public boolean isPersonalDefaultAccount(String userId) {
        UserAccount user = userRepository.findById(userId).orElse(null);
        if (user == null || user.getEmail() == null) return false;
        return normalizeEmail(user.getEmail()).equals(PERSONAL_SCHEDULE_EMAIL);
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public static String dayGroupForDate(LocalDate date) {
        DayOfWeek dow = date.getDayOfWeek();
        if (dow == DayOfWeek.SATURDAY) return "SATURDAY";
        if (dow == DayOfWeek.SUNDAY) return "SUNDAY";
        return "WEEKDAY";
    }

    public PersonalSchedule getOrInitSchedule(String userId) {
        boolean isOwner = isPersonalDefaultAccount(userId);
        PersonalSchedule schedule = scheduleRepository.findByUserId(userId).orElseGet(() -> {
            PersonalSchedule s = new PersonalSchedule();
            s.setUserId(userId);
            s.setTimezone("Asia/Kolkata");
            s.setScheduleProfile(isOwner ? "PERSONAL_WEEKDAY_V2" : "CUSTOM_BLANK");
            s.setInitialized(false);
            s.setCreatedAt(Instant.now());
            s.setUpdatedAt(Instant.now());
            try {
                return scheduleRepository.save(s);
            } catch (DuplicateKeyException ignored) {
                return scheduleRepository.findByUserId(userId).orElse(s);
            }
        });

        if (!schedule.isInitialized()) {
            if (isOwner) {
                List<ScheduleActivity> existing = activityRepository.findByUserIdOrderByDayGroupAscStartTimeAsc(userId);
                if (existing.isEmpty()) {
                    seedPersonalDefaults(userId);
                }
                schedule.setScheduleProfile("PERSONAL_WEEKDAY_V2");
            } else {
                schedule.setScheduleProfile("CUSTOM_BLANK");
            }
            schedule.setInitialized(true);
            schedule.setUpdatedAt(Instant.now());
            scheduleRepository.save(schedule);
        }
        if (schedule.getXpRewardPolicyVersion() < XP_REWARD_POLICY_VERSION) {
            normalizeStoredActivityRewards(userId);
            schedule.setXpRewardPolicyVersion(XP_REWARD_POLICY_VERSION);
            schedule.setUpdatedAt(Instant.now());
            scheduleRepository.save(schedule);
        }
        return schedule;
    }

    private void normalizeStoredActivityRewards(String userId) {
        List<ScheduleActivity> activities = activityRepository.findByUserIdOrderByDayGroupAscStartTimeAsc(userId);
        for (ScheduleActivity activity : activities) {
            if (normalizeActivityRewards(activity)) {
                activity.setUpdatedAt(Instant.now());
                activityRepository.save(activity);
            }
        }
    }

    private boolean normalizeActivityRewards(ScheduleActivity activity) {
        boolean changed = false;
        long allowedActivityXp = activityXpReward(activity);
        if (activity.getXpReward() != allowedActivityXp) {
            activity.setXpReward(allowedActivityXp);
            changed = true;
        }
        for (ScheduleActivity.SubItem sub : subItems(activity)) {
            long allowedSubXp = subItemXpReward(activity, sub);
            if (sub.getXpReward() != allowedSubXp) {
                sub.setXpReward(allowedSubXp);
                changed = true;
            }
        }
        return changed;
    }

    private long activityXpReward(ScheduleActivity activity) {
        if (!isXpEligible(activity.getCategory(), activity.getTitle())) return 0L;
        if (subItems(activity).stream().anyMatch(ScheduleActivity.SubItem::isEnabled)) return 0L;
        return Math.max(0L, activity.getXpReward());
    }

    private long subItemXpReward(ScheduleActivity activity, ScheduleActivity.SubItem sub) {
        if (!isXpEligible(activity.getCategory(), activity.getTitle())
                || !isXpEligible(sub.getCategory(), sub.getTitle())) return 0L;
        return Math.max(0L, sub.getXpReward());
    }

    private boolean isXpEligible(String category, String title) {
        String normalizedCategory = category == null ? "" : category.toUpperCase(Locale.ROOT);
        String normalizedTitle = title == null ? "" : title.trim();
        return !NO_XP_CATEGORIES.contains(normalizedCategory)
                && !NO_XP_TITLE.matcher(normalizedTitle).find()
                && XP_ELIGIBLE_CATEGORIES.contains(normalizedCategory);
    }

    private List<ScheduleActivity.SubItem> subItems(ScheduleActivity activity) {
        return activity.getSubItems() == null ? List.of() : activity.getSubItems();
    }

    public int getLargestFreeQuestWindowMinutes(String userId, String dayGroup) {
        List<ScheduleActivity> activities =
                activityRepository.findByUserIdAndDayGroupOrderByStartTimeAsc(userId, dayGroup);
        if (activities == null || activities.isEmpty()) return 45;

        Set<String> occupiedCategories = Set.of(
                "COLLEGE", "PHARMACY_WORK", "SLEEP", "WAKE_UP", "TRANSITION",
                "BREAK", "REST", "MEAL_HYDRATION"
        );
        List<int[]> occupied = new ArrayList<>();
        for (ScheduleActivity activity : activities) {
            if (!activity.isEnabled() || !occupiedCategories.contains(activity.getCategory())) continue;
            int start = toMinutes(activity.getStartTime());
            int end = toMinutes(activity.getEndTime());
            if (end <= start) {
                occupied.add(new int[]{start, 1440});
                occupied.add(new int[]{0, end});
            } else {
                occupied.add(new int[]{start, end});
            }
        }
        occupied.sort(Comparator.comparingInt(interval -> interval[0]));
        List<int[]> merged = new ArrayList<>();
        for (int[] interval : occupied) {
            if (merged.isEmpty() || interval[0] > merged.get(merged.size() - 1)[1]) {
                merged.add(new int[]{interval[0], interval[1]});
            } else {
                int[] last = merged.get(merged.size() - 1);
                last[1] = Math.max(last[1], interval[1]);
            }
        }

        int largest = 0;
        int cursor = 0;
        for (int[] interval : merged) {
            largest = Math.max(largest, interval[0] - cursor);
            cursor = Math.max(cursor, interval[1]);
        }
        largest = Math.max(largest, 1440 - cursor);
        return Math.max(30, Math.min(120, largest));
    }

    public NotificationPreference getOrCreateNotifPref(String userId) {
        return notifPrefRepository.findByUserId(userId).orElseGet(() -> {
            NotificationPreference p = new NotificationPreference();
            p.setUserId(userId);
            p.setTimezone("Asia/Kolkata");
            p.setUpdatedAt(Instant.now());
            try {
                return notifPrefRepository.save(p);
            } catch (DuplicateKeyException ignored) {
                return notifPrefRepository.findByUserId(userId).orElse(p);
            }
        });
    }

    public Map<String, Object> getScheduleView(String userId, String dateStr, String requestedDayGroup) {
        return getScheduleView(userId, dateStr, requestedDayGroup, null);
    }

    public Map<String, Object> getScheduleView(String userId, String dateStr, String requestedDayGroup, Map<String, Object> precomputedStats) {
        PersonalSchedule schedule = getOrInitSchedule(userId);
        ZonedDateTime nowIst = ZonedDateTime.now(IST);
        LocalDate targetDate = parseDateOrDefault(dateStr, nowIst.toLocalDate());
        String dayGroup = (requestedDayGroup != null && VALID_DAY_GROUPS.contains(requestedDayGroup.toUpperCase(Locale.ROOT)))
                ? requestedDayGroup.toUpperCase(Locale.ROOT)
                : dayGroupForDate(targetDate);

        String targetDateKey = targetDate.toString();
        List<ScheduleActivity> activities = new ArrayList<>(
                activityRepository.findByUserIdAndDayGroupOrderByStartTimeAsc(userId, dayGroup));
        if (!targetDate.isBefore(nowIst.toLocalDate()) && dayGroup.equals(dayGroupForDate(targetDate))) {
            physicalProgressStateRepository.findByUserId(userId)
                    .map(state -> scheduledTrainingActivity(state, targetDate, dayGroup))
                    .filter(java.util.Objects::nonNull)
                    .ifPresent(activities::add);
        }
        activities.sort(Comparator.comparingInt(a -> toMinutes(a.getStartTime())));

        List<ScheduleCompletion> completions = completionRepository.findByUserIdAndOccurrenceDate(userId, targetDateKey);
        Map<String, ScheduleCompletion> completionMap = new LinkedHashMap<>();
        for (ScheduleCompletion c : completions) {
            completionMap.put(c.getActivityId(), c);
        }

        // Current & next activity strictly computed for today in Asia/Kolkata
        ScheduleActivity currentActivity = null;
        ScheduleActivity nextActivity = null;
        Long secondsToNext = null;
        if (dayGroup.equals(dayGroupForDate(nowIst.toLocalDate()))) {
            LocalTime nowTime = nowIst.toLocalTime();
            int nowMin = nowTime.getHour() * 60 + nowTime.getMinute();
            List<ScheduleActivity> enabled = activities.stream().filter(ScheduleActivity::isEnabled).toList();
            for (ScheduleActivity act : enabled) {
                if (isTimeInsideWindow(nowMin, act.getStartTime(), act.getEndTime())) {
                    if (!"WAKE_UP".equals(act.getCategory()) || currentActivity == null) {
                        currentActivity = act;
                    }
                }
            }
            for (ScheduleActivity act : enabled) {
                int startMin = toMinutes(act.getStartTime());
                if (startMin > nowMin) {
                    nextActivity = act;
                    secondsToNext = Math.max(0L, Duration.between(nowTime, parseTime(act.getStartTime())).getSeconds());
                    break;
                }
            }
            if (nextActivity == null && !enabled.isEmpty()) {
                nextActivity = enabled.get(0);
                int startMin = toMinutes(nextActivity.getStartTime());
                secondsToNext = (long) ((24 * 60 - nowMin) + startMin) * 60L;
            }
        }

        // Healthy scheduling checks
        double sleepHours = computeSleepDurationHours(activities);
        String sleepNotice = null;
        if (sleepHours > 0 && sleepHours < 7.0) {
            sleepNotice = String.format(Locale.ROOT,
                    "Gentle recovery note: your configured sleep window is %.1f hours. Six hours may be insufficient for many adults — consider adjusting your schedule to allow more recovery. Rest and sleep are never penalized.",
                    sleepHours);
        }
        List<String> overlapWarnings = computeOverlapWarnings(activities);
        List<String> consecutiveWorkoutWarnings = computeConsecutiveWorkoutWarnings(userId, targetDate, activities);

        Map<String, Object> dailyProgress = computeDailyProgress(activities, completions);
        DailyReview review = reviewRepository.findByUserIdAndReviewDate(userId, targetDateKey).orElseGet(() -> emptyReview(userId, targetDateKey));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("schedule", schedule);
        out.put("isPersonalDefaultAccount", isPersonalDefaultAccount(userId));
        out.put("timezone", IST.getId());
        out.put("nowIst", nowIst.toString());
        out.put("todayDateIst", nowIst.toLocalDate().toString());
        out.put("selectedDate", targetDateKey);
        out.put("dayOfWeek", targetDate.getDayOfWeek().name());
        out.put("dayGroup", dayGroup);
        out.put("activities", activities);
        out.put("completions", completionMap);
        out.put("currentActivity", currentActivity);
        out.put("nextActivity", nextActivity);
        out.put("secondsToNext", secondsToNext);
        out.put("sleepDurationHours", sleepHours);
        out.put("sleepHealthNotice", sleepNotice);
        out.put("overlapWarnings", overlapWarnings);
        out.put("consecutiveWorkoutWarnings", consecutiveWorkoutWarnings);
        out.put("dailyProgress", dailyProgress);
        out.put("notificationPref", getOrCreateNotifPref(userId));
        out.put("todayReview", review);
        out.put("stats", precomputedStats != null ? precomputedStats : playerProfileService.getStats(userId));
        return out;
    }

    public Map<String, Object> createActivity(String userId, Map<String, Object> req) {
        getOrInitSchedule(userId);
        String title = str(req.get("title"));
        if (title.isBlank()) throw new BusinessException(HttpStatus.BAD_REQUEST, "Activity title is required");
        String dayGroup = str(req.get("dayGroup")).toUpperCase(Locale.ROOT);
        if (!VALID_DAY_GROUPS.contains(dayGroup)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "dayGroup must be WEEKDAY, SATURDAY, or SUNDAY");
        }
        String startTime = validateTime(str(req.get("startTime")), "startTime");
        String endTime = validateTime(str(req.get("endTime")), "endTime");

        Instant now = Instant.now();
        ScheduleActivity a = new ScheduleActivity();
        a.setUserId(userId);
        a.setDayGroup(dayGroup);
        a.setTitle(title);
        a.setDescription(str(req.get("description")));
        a.setCategory(blankTo(str(req.get("category")).toUpperCase(Locale.ROOT), "CUSTOM"));
        a.setStartTime(startTime);
        a.setEndTime(endTime);
        a.setXpReward(clampXp(req.get("xpReward"), defaultXpForCategory(a.getCategory())));
        a.setEnabled(req.get("enabled") == null || Boolean.TRUE.equals(req.get("enabled")));
        a.setPrimaryCommitment(Boolean.TRUE.equals(req.get("primaryCommitment")));
        a.setFlexibleSlot(Boolean.TRUE.equals(req.get("flexibleSlot")));
        a.setEditable(true);
        a.setDefaultSeed(false);
        a.setParentActivityId(blankToNull(str(req.get("parentActivityId"))));
        a.setMuscleGroupHint(blankToNull(str(req.get("muscleGroupHint"))));
        a.setNotificationEnabled(req.get("notificationEnabled") == null || Boolean.TRUE.equals(req.get("notificationEnabled")));
        a.setNotificationTitle(blankTo(str(req.get("notificationTitle")), title));
        a.setNotificationMessage(blankTo(str(req.get("notificationMessage")), title + " has started."));
        a.setReminderOffsetMinutes(clampInt(req.get("reminderOffsetMinutes"), 0, -60, 30));
        a.setEndNotificationEnabled(Boolean.TRUE.equals(req.get("endNotificationEnabled")));
        a.setEndNotificationMessage(blankToNull(str(req.get("endNotificationMessage"))));
        if (req.get("checklistSteps") instanceof List<?> list) {
            a.setChecklistSteps(list.stream().map(Object::toString).map(String::trim).filter(s -> !s.isBlank()).toList());
        }
        if (req.get("subItems") instanceof List<?> subs) {
            a.setSubItems(parseSubItems(subs));
        }
        normalizeActivityRewards(a);
        ensureNoPlannedWorkoutOverlap(userId, a);
        a.setCreatedAt(now);
        a.setUpdatedAt(now);

        ScheduleActivity saved = activityRepository.save(a);
        List<ScheduleActivity> allDay = activityRepository.findByUserIdAndDayGroupOrderByStartTimeAsc(userId, dayGroup);
        auditLogService.record(userId, "SCHEDULE_ACTIVITY_CREATED", "schedule_activities", saved.getId(),
                saved.getDayGroup() + " " + saved.getStartTime() + "-" + saved.getEndTime() + " " + saved.getTitle());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("activity", saved);
        out.put("overlapWarnings", computeOverlapWarnings(allDay));
        return out;
    }

    public Map<String, Object> updateActivity(String userId, String activityId, Map<String, Object> req) {
        ScheduleActivity a = activityRepository.findByIdAndUserId(activityId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Schedule activity not found"));

        if (req.containsKey("title") && !str(req.get("title")).isBlank()) a.setTitle(str(req.get("title")));
        if (req.containsKey("description")) a.setDescription(str(req.get("description")));
        if (req.containsKey("category") && !str(req.get("category")).isBlank()) {
            a.setCategory(str(req.get("category")).toUpperCase(Locale.ROOT));
        }
        if (req.containsKey("dayGroup") && VALID_DAY_GROUPS.contains(str(req.get("dayGroup")).toUpperCase(Locale.ROOT))) {
            a.setDayGroup(str(req.get("dayGroup")).toUpperCase(Locale.ROOT));
        }
        if (req.containsKey("startTime")) a.setStartTime(validateTime(str(req.get("startTime")), "startTime"));
        if (req.containsKey("endTime")) a.setEndTime(validateTime(str(req.get("endTime")), "endTime"));
        if (req.containsKey("xpReward")) a.setXpReward(clampXp(req.get("xpReward"), a.getXpReward()));
        if (req.containsKey("enabled")) a.setEnabled(Boolean.TRUE.equals(req.get("enabled")));
        if (req.containsKey("flexibleSlot")) a.setFlexibleSlot(Boolean.TRUE.equals(req.get("flexibleSlot")));
        if (req.containsKey("primaryCommitment")) a.setPrimaryCommitment(Boolean.TRUE.equals(req.get("primaryCommitment")));
        if (req.containsKey("muscleGroupHint")) a.setMuscleGroupHint(blankToNull(str(req.get("muscleGroupHint"))));
        if (req.containsKey("notificationEnabled")) a.setNotificationEnabled(Boolean.TRUE.equals(req.get("notificationEnabled")));
        if (req.containsKey("notificationTitle")) a.setNotificationTitle(str(req.get("notificationTitle")));
        if (req.containsKey("notificationMessage")) a.setNotificationMessage(str(req.get("notificationMessage")));
        if (req.containsKey("reminderOffsetMinutes")) {
            a.setReminderOffsetMinutes(clampInt(req.get("reminderOffsetMinutes"), a.getReminderOffsetMinutes(), -60, 30));
        }
        if (req.containsKey("endNotificationEnabled")) a.setEndNotificationEnabled(Boolean.TRUE.equals(req.get("endNotificationEnabled")));
        if (req.containsKey("endNotificationMessage")) a.setEndNotificationMessage(blankToNull(str(req.get("endNotificationMessage"))));
        if (req.get("checklistSteps") instanceof List<?> list) {
            a.setChecklistSteps(list.stream().map(Object::toString).map(String::trim).filter(s -> !s.isBlank()).toList());
        }
        if (req.get("subItems") instanceof List<?> subs) {
            a.setSubItems(parseSubItems(subs));
        }
        normalizeActivityRewards(a);
        ensureNoPlannedWorkoutOverlap(userId, a);
        a.setUpdatedAt(Instant.now());
        ScheduleActivity saved = activityRepository.save(a);
        List<ScheduleActivity> allDay = activityRepository.findByUserIdAndDayGroupOrderByStartTimeAsc(userId, saved.getDayGroup());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("activity", saved);
        out.put("overlapWarnings", computeOverlapWarnings(allDay));
        return out;
    }

    public void deleteActivity(String userId, String activityId) {
        ScheduleActivity a = activityRepository.findByIdAndUserId(activityId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Schedule activity not found"));
        activityRepository.delete(a);
        auditLogService.record(userId, "SCHEDULE_ACTIVITY_DELETED", "schedule_activities", activityId, a.getTitle());
    }

    public Map<String, Object> rescheduleActivity(String userId, String activityId, Map<String, Object> req) {
        ScheduleActivity a = activityRepository.findByIdAndUserId(activityId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Schedule activity not found"));
        String oldTime = a.getStartTime() + "-" + a.getEndTime();
        String newStart = validateTime(str(req.get("startTime")), "startTime");
        String newEnd = validateTime(str(req.get("endTime")), "endTime");
        a.setStartTime(newStart);
        a.setEndTime(newEnd);
        if (req.containsKey("dayGroup") && VALID_DAY_GROUPS.contains(str(req.get("dayGroup")).toUpperCase(Locale.ROOT))) {
            a.setDayGroup(str(req.get("dayGroup")).toUpperCase(Locale.ROOT));
        }
        ensureNoPlannedWorkoutOverlap(userId, a);
        a.setUpdatedAt(Instant.now());
        ScheduleActivity saved = activityRepository.save(a);

        // Record reschedule history on today's occurrence if provided
        String dateKey = parseDateOrDefault(str(req.get("date")), LocalDate.now(IST)).toString();
        ScheduleCompletion comp = getOrCreateCompletionDoc(userId, saved, dateKey);
        comp.setRescheduledFromTime(oldTime);
        comp.setRescheduledToTime(newStart + "-" + newEnd);
        comp.setUpdatedAt(Instant.now());
        completionRepository.save(comp);

        List<ScheduleActivity> allDay = activityRepository.findByUserIdAndDayGroupOrderByStartTimeAsc(userId, saved.getDayGroup());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("activity", saved);
        out.put("overlapWarnings", computeOverlapWarnings(allDay));
        return out;
    }

    public ScheduleCompletion startActivity(String userId, String activityId, String dateStr) {
        ScheduleActivity a = activityRepository.findByIdAndUserId(activityId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Schedule activity not found"));
        String dateKey = parseDateOrDefault(dateStr, LocalDate.now(IST)).toString();
        ScheduleCompletion comp = getOrCreateCompletionDoc(userId, a, dateKey);
        if ("COMPLETED".equals(comp.getStatus())) {
            return comp;
        }
        // ZERO XP on merely starting an activity or timer!
        comp.setStatus("IN_PROGRESS");
        if (comp.getStartedAt() == null) comp.setStartedAt(Instant.now());
        comp.setUpdatedAt(Instant.now());
        return completionRepository.save(comp);
    }

    public Map<String, Object> completeActivity(String userId, String activityId, Map<String, Object> req) {
        ScheduleActivity a = activityRepository.findByIdAndUserId(activityId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Schedule activity not found"));
        if (!a.isEnabled()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Disabled activity cannot be completed.");
        }
        String dateKey = parseDateOrDefault(str(req != null ? req.get("date") : null), LocalDate.now(IST)).toString();
        String subKey = req != null ? blankToNull(str(req.get("subKey"))) : null;

        // Optional sub-item completion (e.g., 5:00-6:00 AM podcast / reading / workout)
        if (subKey != null) {
            return completeSubItem(userId, a, dateKey, subKey, req);
        }

        // Ensure completion doc exists before atomic conditional transition
        ScheduleCompletion pre = getOrCreateCompletionDoc(userId, a, dateKey);
        if ("COMPLETED".equals(pre.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "This scheduled activity is already completed for " + dateKey + "; duplicate XP blocked.");
        }

        long awardXp = activityXpReward(a);
        String evidence = req == null ? "" : str(req.get("notes")).trim();
        if (awardXp > 0L && evidence.length() < 8) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Add at least 8 characters describing the completed activity before claiming XP.");
        }

        Instant now = Instant.now();
        Query q = new Query(Criteria.where("userId").is(userId)
                .and("activityId").is(activityId)
                .and("occurrenceDate").is(dateKey)
                .and("status").ne("COMPLETED"));
        Update u = new Update()
                .set("status", "COMPLETED")
                .set("completedAt", now)
                .set("updatedAt", now)
                .set("activityTitle", a.getTitle())
                .set("category", a.getCategory());
        if (pre.getStartedAt() == null) u.set("startedAt", now);
        if (req != null) {
            if (req.get("notes") != null) u.set("notes", str(req.get("notes")));
            if (req.get("durationMinutes") != null) u.set("durationMinutes", clampInt(req.get("durationMinutes"), 10, 1, 720));
            if (req.get("breakMinutesTaken") != null) u.set("breakMinutesTaken", clampInt(req.get("breakMinutesTaken"), 0, 0, 240));
            if (req.get("practiceQuestionsSolved") != null) u.set("practiceQuestionsSolved", clampInt(req.get("practiceQuestionsSolved"), 0, 0, 1000));
            if (req.get("muscleGroup") != null) u.set("muscleGroup", blankToNull(str(req.get("muscleGroup"))));
            if (req.get("syllabusTopics") instanceof List<?> topics) {
                u.set("syllabusTopics", topics.stream().map(Object::toString).map(String::trim).filter(s -> !s.isBlank()).toList());
            }
        }

        ScheduleCompletion updated = mongoTemplate.findAndModify(
                q, u, FindAndModifyOptions.options().returnNew(true), ScheduleCompletion.class);
        if (updated == null) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "This scheduled activity is already completed for " + dateKey + "; duplicate XP blocked.");
        }

        XpTransaction tx = null;
        if (awardXp > 0L) {
            String note = "Schedule Quest: " + a.getTitle() + " (" + dateKey + ")";
            tx = xpLedgerService.awardVerifiedXp(
                    userId, null, a.getId(), Enums.ActivityCategory.SCHEDULE_QUEST,
                    awardXp, evidence, "SCH:" + userId + ":" + a.getId() + ":" + dateKey, note
            );
            updated.setXpAwarded(updated.getXpAwarded() + awardXp);
            updated.setRewardTransactionUid(tx.getTransactionUid());
            completionRepository.save(updated);
        }

        // Optional in-app end-of-shift notification for Sunday Pharmacy work etc.
        if (a.isEndNotificationEnabled()) {
            notificationService.notifyIfEnabled(
                    userId, Enums.NotificationType.SCHEDULE_REMINDER,
                    a.getTitle() + " Completed",
                    blankTo(a.getEndNotificationMessage(), "Activity completed cleanly. Great consistency!"),
                    "/schedule"
            );
        }

        auditLogService.record(userId, "SCHEDULE_COMPLETED", "schedule_completions", updated.getId(),
                a.getTitle() + " on " + dateKey + " (+" + awardXp + " XP)");

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("completion", updated);
        out.put("xpAwarded", awardXp);
        out.put("xpTransaction", tx);
        out.put("stats", playerProfileService.getStats(userId));
        return out;
    }

    private Map<String, Object> completeSubItem(String userId, ScheduleActivity a, String dateKey, String subKey, Map<String, Object> req) {
        ScheduleActivity.SubItem sub = a.getSubItems().stream()
                .filter(s -> subKey.equals(s.getKey()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Sub-activity not found: " + subKey));

        ScheduleCompletion pre = getOrCreateCompletionDoc(userId, a, dateKey);
        if (pre.getCompletedSubKeys().contains(subKey)) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "Sub-activity '" + sub.getTitle() + "' already completed for " + dateKey + "; duplicate XP blocked.");
        }

        long awardXp = subItemXpReward(a, sub);
        String evidence = req == null ? "" : str(req.get("notes")).trim();
        if (awardXp > 0L && evidence.length() < 8) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Add at least 8 characters describing the completed activity before claiming XP.");
        }

        Instant now = Instant.now();
        Query q = new Query(Criteria.where("userId").is(userId)
                .and("activityId").is(a.getId())
                .and("occurrenceDate").is(dateKey)
                .and("completedSubKeys").ne(subKey));
        Update u = new Update()
                .addToSet("completedSubKeys", subKey)
                .set("updatedAt", now);
        if (!"COMPLETED".equals(pre.getStatus())) {
            u.set("status", "IN_PROGRESS");
            if (pre.getStartedAt() == null) u.set("startedAt", now);
        }

        ScheduleCompletion updated = mongoTemplate.findAndModify(
                q, u, FindAndModifyOptions.options().returnNew(true), ScheduleCompletion.class);
        if (updated == null) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "Sub-activity '" + sub.getTitle() + "' already completed for " + dateKey + "; duplicate XP blocked.");
        }

        XpTransaction tx = null;
        if (awardXp > 0L) {
            String note = "Schedule Block: " + sub.getTitle() + " (" + dateKey + ")";
            tx = xpLedgerService.awardVerifiedXp(
                    userId, null, a.getId() + ":" + subKey, Enums.ActivityCategory.SCHEDULE_QUEST,
                    awardXp, evidence, "SCHSUB:" + userId + ":" + a.getId() + ":" + subKey + ":" + dateKey, note
            );
            updated.setXpAwarded(updated.getXpAwarded() + awardXp);
            updated.getSubRewardTxUids().add(tx.getTransactionUid());
            completionRepository.save(updated);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("completion", updated);
        out.put("xpAwarded", awardXp);
        out.put("xpTransaction", tx);
        out.put("stats", playerProfileService.getStats(userId));
        return out;
    }

    public ScheduleCompletion skipActivity(String userId, String activityId, String dateStr, String reason) {
        ScheduleActivity a = activityRepository.findByIdAndUserId(activityId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Schedule activity not found"));
        String dateKey = parseDateOrDefault(dateStr, LocalDate.now(IST)).toString();
        ScheduleCompletion comp = getOrCreateCompletionDoc(userId, a, dateKey);
        if ("COMPLETED".equals(comp.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Completed activity cannot be marked skipped.");
        }
        // Skipped activities award ZERO XP and never penalize rest/sleep
        comp.setStatus("SKIPPED");
        comp.setSkippedAt(Instant.now());
        if (reason != null && !reason.isBlank()) comp.setNotes(reason.trim());
        comp.setUpdatedAt(Instant.now());
        return completionRepository.save(comp);
    }

    public PersonalSchedule setPaused(String userId, boolean paused) {
        PersonalSchedule s = getOrInitSchedule(userId);
        s.setPaused(paused);
        s.setUpdatedAt(Instant.now());
        return scheduleRepository.save(s);
    }

    public Map<String, Object> restoreDefaults(String userId) {
        return restoreDefaults(userId, true);
    }

    public Map<String, Object> restoreDefaults(String userId, boolean confirmed) {
        if (!isPersonalDefaultAccount(userId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "Default personal timetable is restricted to its designated account only.");
        }
        List<ScheduleActivity> existing = activityRepository.findByUserIdOrderByDayGroupAscStartTimeAsc(userId);
        boolean hasCustom = existing.stream().anyMatch(a -> !a.isDefaultSeed());
        if (!existing.isEmpty() && !confirmed) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    hasCustom
                            ? "Confirmation required before restoring defaults. Custom activities will be preserved."
                            : "Confirmation required before restoring default timetable.");
        }
        activityRepository.deleteByUserIdAndIsDefaultSeedTrue(userId);
        seedPersonalDefaults(userId);
        PersonalSchedule s = getOrInitSchedule(userId);
        s.setPaused(false);
        s.setScheduleProfile("PERSONAL_WEEKDAY_V2");
        s.setUpdatedAt(Instant.now());
        scheduleRepository.save(s);
        return getScheduleView(userId, null, "WEEKDAY");
    }

    public PersonalSchedule updateFocusSettings(String userId, Map<String, Object> req) {
        PersonalSchedule s = getOrInitSchedule(userId);
        PersonalSchedule.FocusSettings fs = s.getFocusSettings() != null ? s.getFocusSettings() : new PersonalSchedule.FocusSettings();
        fs.setFocusMinutes(clampInt(req.get("focusMinutes"), fs.getFocusMinutes(), 5, 120));
        fs.setBreakMinutes(clampInt(req.get("breakMinutes"), fs.getBreakMinutes(), 1, 30));
        fs.setAltFocusMinutes(clampInt(req.get("altFocusMinutes"), fs.getAltFocusMinutes(), 5, 120));
        s.setFocusSettings(fs);
        if (req.containsKey("sleepWarningDismissed")) {
            s.setSleepWarningDismissed(Boolean.TRUE.equals(req.get("sleepWarningDismissed")));
        }
        s.setUpdatedAt(Instant.now());
        return scheduleRepository.save(s);
    }

    public NotificationPreference updateNotifPref(String userId, Map<String, Object> req) {
        NotificationPreference p = getOrCreateNotifPref(userId);
        if (req.containsKey("scheduleRemindersEnabled")) p.setScheduleRemindersEnabled(Boolean.TRUE.equals(req.get("scheduleRemindersEnabled")));
        if (req.containsKey("inAppEnabled")) p.setInAppEnabled(Boolean.TRUE.equals(req.get("inAppEnabled")));
        if (req.containsKey("browserNotificationsEnabled")) p.setBrowserNotificationsEnabled(Boolean.TRUE.equals(req.get("browserNotificationsEnabled")));
        if (req.containsKey("mealHydrationReminders")) p.setMealHydrationReminders(Boolean.TRUE.equals(req.get("mealHydrationReminders")));
        if (req.containsKey("sleepReminderEnabled")) p.setSleepReminderEnabled(Boolean.TRUE.equals(req.get("sleepReminderEnabled")));
        if (req.containsKey("defaultOffsetMinutes")) p.setDefaultOffsetMinutes(clampInt(req.get("defaultOffsetMinutes"), 0, -60, 30));
        if (req.containsKey("permissionStatus")) p.setPermissionStatus(str(req.get("permissionStatus")));
        p.setTimezone("Asia/Kolkata");
        p.setUpdatedAt(Instant.now());
        return notifPrefRepository.save(p);
    }

    public DailyReview getReview(String userId, String dateStr) {
        String dateKey = parseDateOrDefault(dateStr, LocalDate.now(IST)).toString();
        return reviewRepository.findByUserIdAndReviewDate(userId, dateKey).orElseGet(() -> emptyReview(userId, dateKey));
    }

    @SuppressWarnings("unchecked")
    public DailyReview saveReview(String userId, Map<String, Object> req) {
        String dateKey = parseDateOrDefault(str(req.get("reviewDate")), LocalDate.now(IST)).toString();
        DailyReview r = reviewRepository.findByUserIdAndReviewDate(userId, dateKey).orElseGet(() -> emptyReview(userId, dateKey));
        if (req.get("topThree") instanceof Map<?, ?> t) {
            DailyReview.TopThree tt = r.getTopThree() != null ? r.getTopThree() : new DailyReview.TopThree();
            if (t.containsKey("govExamTask")) tt.setGovExamTask(str(t.get("govExamTask")));
            if (t.containsKey("academicOrTechTask")) tt.setAcademicOrTechTask(str(t.get("academicOrTechTask")));
            if (t.containsKey("personalDevTask")) tt.setPersonalDevTask(str(t.get("personalDevTask")));
            if (t.containsKey("govDone")) tt.setGovDone(Boolean.TRUE.equals(t.get("govDone")));
            if (t.containsKey("academicDone")) tt.setAcademicDone(Boolean.TRUE.equals(t.get("academicDone")));
            if (t.containsKey("personalDone")) tt.setPersonalDone(Boolean.TRUE.equals(t.get("personalDone")));
            r.setTopThree(tt);
        }
        if (req.containsKey("completedSummary")) r.setCompletedSummary(str(req.get("completedSummary")));
        if (req.containsKey("learnedSummary")) r.setLearnedSummary(str(req.get("learnedSummary")));
        if (req.containsKey("distractedBySummary")) r.setDistractedBySummary(str(req.get("distractedBySummary")));
        if (req.containsKey("improveTomorrow")) r.setImproveTomorrow(str(req.get("improveTomorrow")));
        if (req.containsKey("tomorrowTopTask")) r.setTomorrowTopTask(str(req.get("tomorrowTopTask")));
        if (r.getCompletedSummary() != null && !r.getCompletedSummary().isBlank()) {
            r.setSubmittedAt(Instant.now());
        }
        r.setUpdatedAt(Instant.now());
        return reviewRepository.save(r);
    }

    public DailyReview addDistraction(String userId, Map<String, Object> req) {
        String dateKey = parseDateOrDefault(str(req.get("reviewDate")), LocalDate.now(IST)).toString();
        String type = blankTo(str(req.get("type")).toUpperCase(Locale.ROOT), "INTERRUPTION");
        if (!Set.of("PHONE", "SOCIAL_MEDIA", "BROWSING", "INTERRUPTION").contains(type)) {
            type = "INTERRUPTION";
        }
        int minutes = clampInt(req.get("minutes"), 10, 1, 480);
        DailyReview r = reviewRepository.findByUserIdAndReviewDate(userId, dateKey).orElseGet(() -> emptyReview(userId, dateKey));
        DailyReview.DistractionEntry entry = new DailyReview.DistractionEntry();
        entry.setId(UUID.randomUUID().toString());
        entry.setType(type);
        entry.setMinutes(minutes);
        entry.setNote(str(req.get("note")));
        entry.setRecordedAt(Instant.now());
        r.getDistractions().add(entry);
        r.setUpdatedAt(Instant.now());
        return reviewRepository.save(r);
    }

    public List<FocusSession> listFocusSessions(String userId) {
        return focusRepository.findByUserIdOrderByStartedAtDesc(userId);
    }

    public Map<String, Object> saveFocusSession(String userId, Map<String, Object> req) {
        int planned = clampInt(req.get("plannedMinutes"), 25, 1, 180);
        int actual = clampInt(req.get("actualMinutes"), planned, 0, 240);
        String status = blankTo(str(req.get("status")).toUpperCase(Locale.ROOT), "COMPLETED");
        if (!Set.of("COMPLETED", "CANCELLED").contains(status)) status = "COMPLETED";
        String mode = blankTo(str(req.get("mode")).toUpperCase(Locale.ROOT), "POMODORO_25");
        String dateKey = parseDateOrDefault(str(req.get("sessionDate")), LocalDate.now(IST)).toString();

        FocusSession fs = new FocusSession();
        fs.setUserId(userId);
        fs.setActivityId(blankToNull(str(req.get("activityId"))));
        fs.setSessionDate(dateKey);
        fs.setMode(mode);
        fs.setPlannedMinutes(planned);
        fs.setActualMinutes(actual);
        fs.setStatus(status);
        fs.setTopic(str(req.get("topic")));
        fs.setNotes(str(req.get("notes")));
        fs.setStartedAt(Instant.now().minus(Duration.ofMinutes(actual)));
        fs.setCompletedAt(Instant.now());
        FocusSession saved = focusRepository.save(fs);

        // Award small +2 XP only on completed non-break focus sessions >= 10 minutes
        long awardXp = 0L;
        if ("COMPLETED".equals(status) && !"SHORT_BREAK_5".equals(mode) && actual >= 10) {
            awardXp = 2L;
            String ev = (saved.getNotes() != null && saved.getNotes().length() >= 8)
                    ? saved.getNotes()
                    : "Completed " + actual + "-minute focus session (" + mode + ")";
            XpTransaction tx = xpLedgerService.awardVerifiedXp(
                    userId, null, saved.getId(), Enums.ActivityCategory.SCHEDULE_QUEST,
                    awardXp, ev, "FOC:" + saved.getId(),
                    "Focus Session: " + blankTo(saved.getTopic(), mode + " (" + actual + " min)")
            );
            saved.setXpAwarded(awardXp);
            saved.setRewardTransactionUid(tx.getTransactionUid());
            saved = focusRepository.save(saved);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("session", saved);
        out.put("xpAwarded", awardXp);
        out.put("stats", playerProfileService.getStats(userId));
        return out;
    }

    public Map<String, Object> getDailyProgress(String userId, String dateStr) {
        LocalDate d = parseDateOrDefault(dateStr, LocalDate.now(IST));
        String dayGroup = dayGroupForDate(d);
        List<ScheduleActivity> acts = activityRepository.findByUserIdAndDayGroupOrderByStartTimeAsc(userId, dayGroup);
        List<ScheduleCompletion> comps = completionRepository.findByUserIdAndOccurrenceDate(userId, d.toString());
        Map<String, Object> p = computeDailyProgress(acts, comps);
        p.put("date", d.toString());
        p.put("dayGroup", dayGroup);
        return p;
    }

    public Map<String, Object> getWeeklyProgress(String userId, String endDateStr) {
        LocalDate end = parseDateOrDefault(endDateStr, LocalDate.now(IST));
        LocalDate start = end.minusDays(6);
        String sKey = start.toString();
        String eKey = end.toString();

        List<ScheduleCompletion> comps = mongoTemplate.find(
                new Query(Criteria.where("userId").is(userId).and("occurrenceDate").gte(sKey).lte(eKey)),
                ScheduleCompletion.class);
        List<FocusSession> focuses = mongoTemplate.find(
                new Query(Criteria.where("userId").is(userId).and("sessionDate").gte(sKey).lte(eKey)),
                FocusSession.class);
        List<DailyReview> reviews = mongoTemplate.find(
                new Query(Criteria.where("userId").is(userId).and("reviewDate").gte(sKey).lte(eKey)),
                DailyReview.class);

        long completedQuests = comps.stream().filter(c -> "COMPLETED".equals(c.getStatus())).count();
        long skippedCount = comps.stream().filter(c -> "SKIPPED".equals(c.getStatus())).count();
        long rescheduledCount = comps.stream().filter(c -> c.getRescheduledFromTime() != null).count();
        long totalXp = comps.stream().mapToLong(ScheduleCompletion::getXpAwarded).sum()
                + focuses.stream().mapToLong(FocusSession::getXpAwarded).sum();

        int govMinutes = 0;
        int readingMinutes = 0;
        int workoutSessions = 0;
        int youtubeTasks = 0;
        int collegeTasks = 0;
        for (ScheduleCompletion c : comps) {
            if (!"COMPLETED".equals(c.getStatus()) && c.getCompletedSubKeys().isEmpty()) continue;
            String cat = c.getCategory() != null ? c.getCategory() : "";
            int dur = c.getDurationMinutes() != null ? c.getDurationMinutes() : 0;
            if ("GOV_PREP".equals(cat) && "COMPLETED".equals(c.getStatus())) govMinutes += dur > 0 ? dur : 30;
            if ("READING".equals(cat) && "COMPLETED".equals(c.getStatus())) readingMinutes += dur > 0 ? dur : 15;
            if ("WORKOUT".equals(cat) && "COMPLETED".equals(c.getStatus())) workoutSessions++;
            if ("YOUTUBE".equals(cat) && "COMPLETED".equals(c.getStatus())) youtubeTasks++;
            if (("COLLEGE_WRITING".equals(cat) || "COLLEGE_FREE_SLOT".equals(cat)) && "COMPLETED".equals(c.getStatus())) collegeTasks++;
            for (String sk : c.getCompletedSubKeys()) {
                if (sk.toLowerCase(Locale.ROOT).contains("reading")) readingMinutes += 15;
                if (sk.toLowerCase(Locale.ROOT).contains("workout")) workoutSessions++;
            }
        }
        int focusCompleted = (int) focuses.stream().filter(f -> "COMPLETED".equals(f.getStatus())).count();
        int focusMinutes = focuses.stream().filter(f -> "COMPLETED".equals(f.getStatus())).mapToInt(FocusSession::getActualMinutes).sum();

        Map<String, Integer> distractionCounts = new LinkedHashMap<>();
        distractionCounts.put("PHONE", 0);
        distractionCounts.put("SOCIAL_MEDIA", 0);
        distractionCounts.put("BROWSING", 0);
        distractionCounts.put("INTERRUPTION", 0);
        int totalDistractionMinutes = 0;
        for (DailyReview r : reviews) {
            for (DailyReview.DistractionEntry de : r.getDistractions()) {
                distractionCounts.put(de.getType(), distractionCounts.getOrDefault(de.getType(), 0) + 1);
                totalDistractionMinutes += de.getMinutes();
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("startDate", sKey);
        out.put("endDate", eKey);
        out.put("completedQuests", completedQuests);
        out.put("xpEarned", totalXp);
        out.put("govExamStudyHours", Math.round((govMinutes / 60.0) * 10.0) / 10.0);
        out.put("readingMinutes", readingMinutes);
        out.put("workoutSessions", workoutSessions);
        out.put("youtubeTasks", youtubeTasks);
        out.put("collegeTasksCompleted", collegeTasks);
        out.put("focusSessions", focusCompleted);
        out.put("focusMinutes", focusMinutes);
        out.put("skippedOrMissed", skippedCount);
        out.put("rescheduledCount", rescheduledCount);
        out.put("distractionCounts", distractionCounts);
        out.put("totalDistractionMinutes", totalDistractionMinutes);
        out.put("reviewsSubmitted", reviews.stream().filter(r -> r.getSubmittedAt() != null).count());
        return out;
    }

    public Map<String, Object> getMonthlyProgress(String userId, String monthStr) {
        java.time.YearMonth ym;
        if (monthStr != null && !monthStr.isBlank()) {
            try {
                ym = java.time.YearMonth.parse(monthStr.trim());
            } catch (Exception e) {
                ym = java.time.YearMonth.now(IST);
            }
        } else {
            ym = java.time.YearMonth.now(IST);
        }
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();
        String sKey = start.toString();
        String eKey = end.toString();

        Query compQ = new Query(Criteria.where("userId").is(userId).and("occurrenceDate").gte(sKey).lte(eKey));
        compQ.fields().include("occurrenceDate").include("status").include("xpAwarded").include("category");
        List<ScheduleCompletion> comps = mongoTemplate.find(compQ, ScheduleCompletion.class);

        Query focusQ = new Query(Criteria.where("userId").is(userId).and("sessionDate").gte(sKey).lte(eKey));
        focusQ.fields().include("sessionDate").include("status").include("xpAwarded").include("actualMinutes");
        List<FocusSession> focuses = mongoTemplate.find(focusQ, FocusSession.class);

        Query revQ = new Query(Criteria.where("userId").is(userId).and("reviewDate").gte(sKey).lte(eKey));
        revQ.fields().include("reviewDate").include("submittedAt");
        List<DailyReview> reviews = mongoTemplate.find(revQ, DailyReview.class);

        Map<String, Integer> completedByDate = new LinkedHashMap<>();
        Map<String, Long> xpByDate = new LinkedHashMap<>();
        Map<String, Boolean> reviewByDate = new LinkedHashMap<>();

        long totalCompleted = 0;
        long totalSkipped = 0;
        long totalXp = 0;
        for (ScheduleCompletion c : comps) {
            String dk = c.getOccurrenceDate();
            if ("COMPLETED".equals(c.getStatus())) {
                totalCompleted++;
                completedByDate.merge(dk, 1, Integer::sum);
            } else if ("SKIPPED".equals(c.getStatus())) {
                totalSkipped++;
            }
            if (c.getXpAwarded() > 0) {
                totalXp += c.getXpAwarded();
                xpByDate.merge(dk, c.getXpAwarded(), Long::sum);
            }
        }
        int focusCompleted = 0;
        int focusMinutes = 0;
        for (FocusSession f : focuses) {
            if ("COMPLETED".equals(f.getStatus())) {
                focusCompleted++;
                focusMinutes += f.getActualMinutes();
            }
            if (f.getXpAwarded() > 0) {
                totalXp += f.getXpAwarded();
                xpByDate.merge(f.getSessionDate(), f.getXpAwarded(), Long::sum);
            }
        }
        for (DailyReview r : reviews) {
            if (r.getSubmittedAt() != null && r.getReviewDate() != null) {
                reviewByDate.put(r.getReviewDate(), true);
            }
        }

        List<Map<String, Object>> days = new ArrayList<>();
        int activeDays = 0;
        for (LocalDate cur = start; !cur.isAfter(end); cur = cur.plusDays(1)) {
            String dk = cur.toString();
            int cc = completedByDate.getOrDefault(dk, 0);
            long xp = xpByDate.getOrDefault(dk, 0L);
            if (cc > 0 || xp > 0) activeDays++;
            Map<String, Object> cell = new LinkedHashMap<>();
            cell.put("date", dk);
            cell.put("dayOfMonth", cur.getDayOfMonth());
            cell.put("dayOfWeek", cur.getDayOfWeek().name().substring(0, 3));
            cell.put("dayGroup", dayGroupForDate(cur));
            cell.put("completedCount", cc);
            cell.put("xpEarned", xp);
            cell.put("hasReview", reviewByDate.getOrDefault(dk, false));
            days.add(cell);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("month", ym.toString());
        out.put("startDate", sKey);
        out.put("endDate", eKey);
        out.put("firstDayOffset", start.getDayOfWeek().getValue() - 1);
        out.put("totalCompleted", totalCompleted);
        out.put("totalSkipped", totalSkipped);
        out.put("totalXpEarned", totalXp);
        out.put("activeDays", activeDays);
        out.put("focusSessions", focusCompleted);
        out.put("focusMinutes", focusMinutes);
        out.put("reviewsSubmitted", reviewByDate.size());
        out.put("days", days);
        return out;
    }

    // --- Default Personal Timetable Seeder (ONLY called for normalized perumal192008@gmail.com) ---
    private void seedPersonalDefaults(String userId) {
        Instant now = Instant.now();
        List<ScheduleActivity> list = new ArrayList<>();

        List<ScheduleActivity.SubItem> learnSubs = List.of(
                sub("podcast", "Podcast Listening", "PODCAST", 20, 3L),
                sub("reading", "Book Reading", "READING", 15, 5L),
                sub("workout", "Workout", "WORKOUT", 20, 8L),
                sub("micro_breaks", "Short Breaks", "BREAK", 5, 0L)
        );
        List<String> medSteps = List.of(
                "Sit comfortably.",
                "Relax your body.",
                "Look calmly at a fixed point or wall.",
                "Breathe naturally.",
                "Bring attention back whenever distracted.",
                "Do not force your eyes or stare until uncomfortable."
        );
        List<String> govSteps = List.of(
                "Read one topic.",
                "Revise a previous topic.",
                "Solve practice questions.",
                "Record completed syllabus topics.",
                "Track study duration.",
                "Save notes and progress."
        );

        // MONDAY TO FRIDAY — COLLEGE DAYS (12 clean non-overlapping blocks)
        list.add(seed(userId, "WEEKDAY", "WD_WAKE_FRESH", "Wake up and fresh up", "WAKE_UP", "04:00", "04:30", 0L,
                "Morning wake-up check-in and fresh-up routine before meditation.", false, false,
                "Wake Up!", "Wake Up! Your LIFEQUEST daily mission has started.",
                List.of("Drink a glass of water", "Freshen up and wear comfortable clothes"), List.of(), now));

        list.add(seed(userId, "WEEKDAY", "WD_MED", "Meditation and focus training", "MEDITATION", "04:30", "04:40", 3L,
                "Gentle 10-minute focus training using a relaxed fixed point and natural breathing.", false, false,
                "Focus Training", "Focus Training: Begin your 10-minute meditation session.",
                medSteps, List.of(), now));

        list.add(seed(userId, "WEEKDAY", "WD_BRK1", "Break", "BREAK", "04:40", "05:00", 0L,
                "20-minute rest buffer before learning and workout. Rest is never penalized.", false, true,
                "Short Break", "Take a calm 20-minute break before your learning hour.",
                List.of(), List.of(), now));

        list.add(seed(userId, "WEEKDAY", "WD_LEARN", "Podcast, book reading and workout", "LEARNING", "05:00", "06:00", 0L,
                "Divide this hour into podcast listening, book reading, workout, and short breaks. All durations are editable.", false, true,
                "Knowledge & Fitness Hour", "Knowledge & Fitness Hour: Podcasts, reading and workout.",
                List.of("Adjust sub-session durations to match today's energy", "Stop any workout if you feel sharp pain"), learnSubs, now));

        list.add(seed(userId, "WEEKDAY", "WD_BRK2", "Break", "BREAK", "06:00", "06:10", 0L,
                "10-minute break to hydrate and reset before government exam study.", false, true,
                "10-Minute Break", "Short break before government exam preparation.",
                List.of(), List.of(), now));

        list.add(seed(userId, "WEEKDAY", "WD_GOV", "Government job preparation", "GOV_PREP", "06:10", "06:40", 10L,
                "Focused 30-minute government exam preparation block.", false, false,
                "Government Exam Preparation", "Government Exam Preparation: Complete today's study quest.",
                govSteps, List.of(), now));

        list.add(seed(userId, "WEEKDAY", "WD_READY", "Get ready and transition", "TRANSITION", "06:40", "07:00", 0L,
                "Morning preparation and college travel buffer.", false, true,
                "Transition Buffer", "Get ready for college — remember water and notes.",
                List.of(), List.of(), now));

        list.add(seed(userId, "WEEKDAY", "WD_COLLEGE", "College", "COLLEGE", "07:00", "17:00", 0L,
                "Primary academic commitment. Add free-period flexible activities separately without overwriting classes.", true, false,
                "College Session", "College Session Started.",
                List.of("Add optional free-period slots for Gov Prep, reading, writing, YouTube scripts, or short naps"), List.of(), now));

        list.add(seed(userId, "WEEKDAY", "WD_BUF1", "Travel, rest, meal or transition", "TRANSITION", "17:00", "18:00", 0L,
                "Editable travel, hydration, meal, and recovery buffer before pharmacy work.", false, true,
                "Evening Transition", "Travel, eat well, and hydrate before your pharmacy shift.",
                List.of(), List.of(), now));

        list.add(seed(userId, "WEEKDAY", "WD_PHARM", "Part-time pharmacy job", "PHARMACY_WORK", "18:00", "21:30", 5L,
                "Evening part-time pharmacy shift.", true, false,
                "Pharmacy Work Shift", "Pharmacy Work Shift Started.",
                List.of("Record shift completion when finished"), List.of(), now));

        list.add(seed(userId, "WEEKDAY", "WD_BUF2", "Dinner and preparation for sleep", "REST", "21:30", "22:00", 0L,
                "Editable dinner, wind-down, and quick End-of-Day Review before sleep.", false, true,
                "Evening Wind-Down", "Dinner time and wind down for sleep.",
                List.of("Record what you learned and tomorrow's top task"), List.of(), now));

        list.add(seed(userId, "WEEKDAY", "WD_SLEEP", "Sleep", "SLEEP", "22:00", "04:00", 0L,
                "Rest and recovery window (6 hours configured; adjustable anytime).", false, true,
                "Sleep Time", "Sleep Time: Complete your day and prepare for tomorrow.",
                List.of(), List.of(), now));

        // SATURDAY — WEEKEND PERSONAL DEVELOPMENT (12 clean non-overlapping blocks; inherits morning & night routine)
        list.add(seed(userId, "SATURDAY", "SAT_WAKE_FRESH", "Wake up and fresh up", "WAKE_UP", "04:00", "04:30", 0L,
                "Weekend wake-up check-in and fresh-up routine.", false, false,
                "Wake Up!", "Wake Up! Your Saturday LIFEQUEST mission has started.",
                List.of("Drink a glass of water", "Freshen up calmly"), List.of(), now));

        list.add(seed(userId, "SATURDAY", "SAT_MED", "Meditation and focus training", "MEDITATION", "04:30", "04:40", 3L,
                "Gentle 10-minute focus training using a relaxed fixed point and natural breathing.", false, false,
                "Focus Training", "Focus Training: Begin your 10-minute meditation session.",
                medSteps, List.of(), now));

        list.add(seed(userId, "SATURDAY", "SAT_BRK1", "Break", "BREAK", "04:40", "05:00", 0L,
                "20-minute rest buffer before learning and workout.", false, true,
                "Short Break", "Take a calm 20-minute break before your learning hour.",
                List.of(), List.of(), now));

        list.add(seed(userId, "SATURDAY", "SAT_LEARN", "Podcast, book reading and workout", "LEARNING", "05:00", "06:00", 0L,
                "Divide this hour into podcast listening, book reading, workout, and short breaks. All durations are editable.", false, true,
                "Knowledge & Fitness Hour", "Knowledge & Fitness Hour: Podcasts, reading and workout.",
                List.of("Adjust sub-session durations to match today's energy"), learnSubs, now));

        list.add(seed(userId, "SATURDAY", "SAT_BRK2", "Break", "BREAK", "06:00", "06:10", 0L,
                "10-minute break to hydrate and reset before government exam study.", false, true,
                "10-Minute Break", "Short break before government exam preparation.",
                List.of(), List.of(), now));

        list.add(seed(userId, "SATURDAY", "SAT_GOV", "Government job preparation", "GOV_PREP", "06:10", "06:40", 10L,
                "Focused 30-minute government exam preparation block.", false, false,
                "Government Exam Preparation", "Government Exam Preparation: Complete today's study quest.",
                govSteps, List.of(), now));

        list.add(seed(userId, "SATURDAY", "SAT_READY", "Get ready and transition", "TRANSITION", "06:40", "07:00", 0L,
                "Morning breakfast and transition into flexible weekend development.", false, true,
                "Transition Buffer", "Transition into your flexible Saturday schedule.",
                List.of(), List.of(), now));

        list.add(seed(userId, "SATURDAY", "SAT_FLEX", "Flexible personal-development time", "FLEXIBLE_DEV", "07:00", "17:00", 0L,
                "Open flexible weekend window (not assumed fully occupied). Add custom time blocks for exam prep, reading, workout, YouTube, college writing, technical learning, or rest.", false, true,
                "Flexible Saturday Schedule", "Flexible Saturday personal-development window started — choose your focus blocks.",
                List.of(
                        "Government exam preparation",
                        "Book reading",
                        "Workout",
                        "Podcast listening",
                        "YouTube script writing",
                        "YouTube video creation and editing",
                        "College assignments and writing",
                        "Technical learning",
                        "Short nap",
                        "Rest and meals"
                ), List.of(), now));

        list.add(seed(userId, "SATURDAY", "SAT_BUF1", "Travel, rest, meal or transition", "TRANSITION", "17:00", "18:00", 0L,
                "Editable travel, hydration, meal, and recovery buffer before pharmacy work.", false, true,
                "Evening Transition", "Travel, rest, and hydrate before your Saturday pharmacy shift.",
                List.of(), List.of(), now));

        list.add(seed(userId, "SATURDAY", "SAT_PHARM", "Part-time pharmacy job", "PHARMACY_WORK", "18:00", "21:30", 5L,
                "Saturday part-time pharmacy shift (editable anytime).", true, false,
                "Pharmacy Work Shift", "Pharmacy Work Shift Started.",
                List.of("Record shift completion when finished"), List.of(), now));

        list.add(seed(userId, "SATURDAY", "SAT_BUF2", "Dinner and preparation for sleep", "REST", "21:30", "22:00", 0L,
                "Editable dinner, wind-down, and End-of-Day Review before sleep.", false, true,
                "Evening Wind-Down", "Dinner time and wind down for sleep.",
                List.of("Record what you learned and tomorrow's top task"), List.of(), now));

        list.add(seed(userId, "SATURDAY", "SAT_SLEEP", "Sleep", "SLEEP", "22:00", "04:00", 0L,
                "Rest and recovery window (6 hours configured; adjustable anytime).", false, true,
                "Sleep Time", "Sleep Time: Complete your day and prepare for tomorrow.",
                List.of(), List.of(), now));

        // SUNDAY — FULL-TIME PHARMACY WORK (10 clean non-overlapping blocks; NO college, NO 6-9:30 PM shift)
        list.add(seed(userId, "SUNDAY", "SUN_WAKE_FRESH", "Wake up and fresh up", "WAKE_UP", "04:00", "04:30", 0L,
                "Sunday wake-up check-in and fresh-up routine.", false, false,
                "Wake Up!", "Wake Up! Your Sunday LIFEQUEST mission has started.",
                List.of("Drink a glass of water", "Freshen up calmly"), List.of(), now));

        list.add(seed(userId, "SUNDAY", "SUN_MED", "Meditation", "MEDITATION", "04:30", "04:40", 3L,
                "Gentle 10-minute focus meditation before learning.", false, false,
                "Focus Training", "Focus Training: Begin your 10-minute meditation session.",
                medSteps, List.of(), now));

        list.add(seed(userId, "SUNDAY", "SUN_BRK1", "Break", "BREAK", "04:40", "05:00", 0L,
                "20-minute rest buffer before learning and workout.", false, true,
                "Short Break", "Take a calm 20-minute break before your learning hour.",
                List.of(), List.of(), now));

        list.add(seed(userId, "SUNDAY", "SUN_LEARN", "Podcast, reading and workout", "LEARNING", "05:00", "06:00", 0L,
                "Divide this hour into podcast listening, book reading, workout, and short breaks. All durations are editable.", false, true,
                "Knowledge & Fitness Hour", "Knowledge & Fitness Hour: Podcasts, reading and workout.",
                List.of("Adjust sub-session durations to match today's energy"), learnSubs, now));

        list.add(seed(userId, "SUNDAY", "SUN_BRK2", "Break", "BREAK", "06:00", "06:10", 0L,
                "10-minute break to hydrate and reset before government exam study.", false, true,
                "10-Minute Break", "Short break before government exam preparation.",
                List.of(), List.of(), now));

        list.add(seed(userId, "SUNDAY", "SUN_GOV", "Government job preparation", "GOV_PREP", "06:10", "06:40", 10L,
                "Focused 30-minute government exam preparation block.", false, false,
                "Government Exam Preparation", "Government Exam Preparation: Complete today's study quest.",
                govSteps, List.of(), now));

        list.add(seed(userId, "SUNDAY", "SUN_READY", "Get ready, breakfast and travel", "TRANSITION", "06:40", "08:00", 0L,
                "Unhurried breakfast, preparation, and travel buffer before full-time pharmacy work.", false, true,
                "Morning Buffer", "Get ready, enjoy breakfast, and travel to work.",
                List.of(), List.of(), now));

        ScheduleActivity sundayWork = seed(userId, "SUNDAY", "SUN_PHARM", "Full-time pharmacy work", "PHARMACY_WORK", "08:00", "19:00", 5L,
                "Sunday full-time pharmacy shift with optional break tracking.", true, false,
                "Full-Time Pharmacy Shift", "Sunday full-time pharmacy shift started (8:00 AM – 7:00 PM).",
                List.of("Log optional breaks taken during shift", "Confirm completion at 7:00 PM for +5 XP"), List.of(), now);
        sundayWork.setEndNotificationEnabled(true);
        sundayWork.setEndNotificationMessage("Full-Time Pharmacy Shift Ended (7:00 PM) — Rest and recover well.");
        list.add(sundayWork);

        list.add(seed(userId, "SUNDAY", "SUN_EVENING", "Travel, dinner, recovery and personal time", "REST", "19:00", "22:00", 0L,
                "Editable Sunday evening buffer for travel, dinner, family/personal time, and recovery.", false, true,
                "Evening Recovery", "Unwind after your full-time shift with dinner, rest, and personal time.",
                List.of("Optional weekly review before sleep"), List.of(), now));

        list.add(seed(userId, "SUNDAY", "SUN_SLEEP", "Sleep", "SLEEP", "22:00", "04:00", 0L,
                "Rest and recovery window (6 hours configured; adjustable anytime).", false, true,
                "Sleep Time", "Sleep Time: Complete your day and prepare for tomorrow.",
                List.of(), List.of(), now));

        activityRepository.saveAll(list);
    }

    private ScheduleActivity seed(String userId, String dayGroup, String seedKey, String title, String category,
                                  String start, String end, long xp, String desc, boolean primary, boolean flexible,
                                  String notifTitle, String notifMsg, List<String> checklist,
                                  List<ScheduleActivity.SubItem> subs, Instant now) {
        ScheduleActivity a = new ScheduleActivity();
        a.setUserId(userId);
        a.setDayGroup(dayGroup);
        a.setSeedKey(seedKey);
        a.setDefaultSeed(true);
        a.setTitle(title);
        a.setCategory(category);
        a.setStartTime(start);
        a.setEndTime(end);
        a.setXpReward(xp);
        a.setDescription(desc);
        a.setPrimaryCommitment(primary);
        a.setFlexibleSlot(flexible);
        a.setEditable(true);
        a.setEnabled(true);
        a.setNotificationEnabled(true);
        a.setNotificationTitle(notifTitle);
        a.setNotificationMessage(notifMsg);
        a.setReminderOffsetMinutes(0);
        a.setChecklistSteps(new ArrayList<>(checklist));
        a.setSubItems(new ArrayList<>(subs));
        a.setCreatedAt(now);
        a.setUpdatedAt(now);
        return a;
    }

    private ScheduleActivity.SubItem sub(String key, String title, String category, int durationMinutes, long xp) {
        ScheduleActivity.SubItem s = new ScheduleActivity.SubItem();
        s.setKey(key);
        s.setTitle(title);
        s.setCategory(category);
        s.setDurationMinutes(durationMinutes);
        s.setXpReward(xp);
        s.setEnabled(true);
        return s;
    }

    private ScheduleCompletion getOrCreateCompletionDoc(String userId, ScheduleActivity a, String dateKey) {
        return completionRepository.findByUserIdAndActivityIdAndOccurrenceDate(userId, a.getId(), dateKey)
                .orElseGet(() -> {
                    ScheduleCompletion c = new ScheduleCompletion();
                    c.setUserId(userId);
                    c.setActivityId(a.getId());
                    c.setActivityTitle(a.getTitle());
                    c.setCategory(a.getCategory());
                    c.setOccurrenceDate(dateKey);
                    c.setStatus("PENDING");
                    c.setCreatedAt(Instant.now());
                    c.setUpdatedAt(Instant.now());
                    try {
                        return completionRepository.save(c);
                    } catch (DuplicateKeyException ignored) {
                        return completionRepository.findByUserIdAndActivityIdAndOccurrenceDate(userId, a.getId(), dateKey).orElse(c);
                    }
                });
    }

    private DailyReview emptyReview(String userId, String dateKey) {
        DailyReview r = new DailyReview();
        r.setUserId(userId);
        r.setReviewDate(dateKey);
        r.setTopThree(new DailyReview.TopThree());
        r.setDistractions(new ArrayList<>());
        return r;
    }

    private Map<String, Object> computeDailyProgress(List<ScheduleActivity> activities, List<ScheduleCompletion> completions) {
        Map<String, ScheduleCompletion> map = new LinkedHashMap<>();
        for (ScheduleCompletion c : completions) map.put(c.getActivityId(), c);

        int questCount = 0;
        int completedCount = 0;
        int skippedCount = 0;
        for (ScheduleActivity a : activities) {
            if (!a.isEnabled() || a.isTrainingPlan()) continue;
            boolean hasRewardableSubItem = subItems(a).stream()
                    .anyMatch(sub -> sub.isEnabled() && subItemXpReward(a, sub) > 0);
            if (activityXpReward(a) > 0 || hasRewardableSubItem) {
                questCount++;
                ScheduleCompletion c = map.get(a.getId());
                if (c != null && "COMPLETED".equals(c.getStatus())) completedCount++;
                else if (c != null && "SKIPPED".equals(c.getStatus())) skippedCount++;
            }
        }
        long xpToday = completions.stream().mapToLong(ScheduleCompletion::getXpAwarded).sum();
        int pct = questCount > 0 ? (int) Math.round((completedCount * 100.0) / questCount) : 0;

        Map<String, Object> p = new LinkedHashMap<>();
        p.put("questCount", questCount);
        p.put("completedCount", completedCount);
        p.put("skippedCount", skippedCount);
        p.put("completionPercent", pct);
        p.put("xpEarnedToday", xpToday);
        return p;
    }

    private double computeSleepDurationHours(List<ScheduleActivity> activities) {
        for (ScheduleActivity a : activities) {
            if (a.isEnabled() && "SLEEP".equals(a.getCategory())) {
                int s = toMinutes(a.getStartTime());
                int e = toMinutes(a.getEndTime());
                int diff = e > s ? (e - s) : ((24 * 60 - s) + e);
                return Math.round((diff / 60.0) * 10.0) / 10.0;
            }
        }
        return 0.0;
    }

    private ScheduleActivity scheduledTrainingActivity(PhysicalProgressState state, LocalDate date, String dayGroup) {
        String day = date.getDayOfWeek().name();
        Map<String, String> sectors = state.getWeeklyWorkoutSectors();
        Map<String, String> times = state.getWeeklyWorkoutStartTimes();
        String sector = sectors == null ? null : sectors.get(day);
        String startTime = times == null ? null : times.get(day);
        if (sector == null || "REST".equalsIgnoreCase(sector) || startTime == null || startTime.isBlank()) return null;

        int duration = Math.min(60, Math.max(10, state.getAvailableMinutesPerDay()));
        LocalTime start = LocalTime.parse(startTime, TIME_FMT);
        LocalTime end = start.plusMinutes(duration);
        if (!end.isAfter(start) || end.equals(LocalTime.MIDNIGHT)) return null;
        String title = switch (sector.toUpperCase(Locale.ROOT)) {
            case "PUSH" -> "Strength Training · Push";
            case "PULL" -> "Strength Training · Pull";
            case "LEGS" -> "Strength Training · Legs";
            case "CORE" -> "Strength Training · Core";
            case "FULL_BODY" -> "Strength Training · Full Body";
            case "CARDIO" -> "Strength Training · Cardio & Core";
            case "RECOVERY" -> "Strength Training · Active Recovery";
            default -> "Strength Training";
        };
        ScheduleActivity activity = new ScheduleActivity();
        activity.setId("training-plan:" + date);
        activity.setUserId(state.getUserId());
        activity.setDayGroup(dayGroup);
        activity.setTitle(title);
        activity.setDescription("Open Physical Training to complete and record this workout.");
        activity.setCategory("WORKOUT");
        activity.setStartTime(start.format(TIME_FMT));
        activity.setEndTime(end.format(TIME_FMT));
        activity.setXpReward(0L);
        activity.setEnabled(true);
        activity.setEditable(false);
        activity.setTrainingPlan(true);
        activity.setMuscleGroupHint(sector);
        activity.setNotificationEnabled(false);
        return activity;
    }

    private void ensureNoPlannedWorkoutOverlap(String userId, ScheduleActivity candidate) {
        if (candidate.isTrainingPlan() || candidate.getStartTime() == null || candidate.getEndTime() == null) return;
        if ("FLEXIBLE_DEV".equals(candidate.getCategory()) || candidate.isFlexibleSlot()) return;
        List<PhysicalProgressState> states = physicalProgressStateRepository.findByUserId(userId).stream().toList();
        if (states.isEmpty()) return;

        for (Map.Entry<String, String> entry : states.get(0).getWeeklyWorkoutSectors().entrySet()) {
            String day = entry.getKey();
            if ("REST".equalsIgnoreCase(entry.getValue())) continue;
            String workoutStartText = states.get(0).getWeeklyWorkoutStartTimes().get(day);
            if (workoutStartText == null || workoutStartText.isBlank()) continue;
            String workoutDayGroup = switch (day) {
                case "SATURDAY" -> "SATURDAY";
                case "SUNDAY" -> "SUNDAY";
                default -> "WEEKDAY";
            };
            if (!workoutDayGroup.equals(candidate.getDayGroup())) continue;

            LocalTime workoutStart = LocalTime.parse(workoutStartText, TIME_FMT);
            LocalTime workoutEnd = workoutStart.plusMinutes(
                    Math.min(60, Math.max(10, states.get(0).getAvailableMinutesPerDay())));
            LocalTime activityStart = LocalTime.parse(candidate.getStartTime(), TIME_FMT);
            LocalTime activityEnd = LocalTime.parse(candidate.getEndTime(), TIME_FMT);
            boolean overlaps = activityEnd.isAfter(activityStart)
                    ? activityStart.isBefore(workoutEnd) && workoutStart.isBefore(activityEnd)
                    : activityStart.isBefore(workoutEnd) || workoutStart.isBefore(activityEnd);
            if (overlaps) {
                throw new BusinessException(HttpStatus.CONFLICT,
                        "This activity overlaps with your planned " + day + " strength workout.");
            }
        }
    }

    private List<String> computeOverlapWarnings(List<ScheduleActivity> activities) {
        List<String> warnings = new ArrayList<>();
        List<ScheduleActivity> check = activities.stream()
                .filter(ScheduleActivity::isEnabled)
                .filter(a -> !"SLEEP".equals(a.getCategory()) && !"WAKE_UP".equals(a.getCategory()))
                .toList();
        for (int i = 0; i < check.size(); i++) {
            ScheduleActivity a = check.get(i);
            int as = toMinutes(a.getStartTime());
            int ae = toMinutes(a.getEndTime());
            if (ae <= as) continue;
            for (int j = i + 1; j < check.size(); j++) {
                ScheduleActivity b = check.get(j);
                int bs = toMinutes(b.getStartTime());
                int be = toMinutes(b.getEndTime());
                if (be <= bs) continue;
                if (as < be && bs < ae) {
                    if ("FLEXIBLE_DEV".equals(a.getCategory()) || "FLEXIBLE_DEV".equals(b.getCategory())) {
                        continue; // Flexible weekend development window intentionally accepts custom sub-blocks
                    }
                    if (a.isPrimaryCommitment() || b.isPrimaryCommitment()) {
                        warnings.add("Overlap notice: '" + a.getTitle() + "' (" + a.getStartTime() + "–" + a.getEndTime()
                                + ") overlaps '" + b.getTitle() + "' (" + b.getStartTime() + "–" + b.getEndTime()
                                + "). Make sure this is an actual free period before starting.");
                    } else {
                        warnings.add("Schedule overlap: '" + a.getTitle() + "' overlaps '" + b.getTitle() + "'.");
                    }
                }
            }
        }
        return warnings;
    }

    private List<String> computeConsecutiveWorkoutWarnings(String userId, LocalDate targetDate, List<ScheduleActivity> todayActivities) {
        List<String> warnings = new ArrayList<>();
        String yest = targetDate.minusDays(1).toString();
        List<ScheduleCompletion> yestComps = completionRepository.findByUserIdAndOccurrenceDate(userId, yest);
        for (ScheduleActivity a : todayActivities) {
            if (!a.isEnabled() || !"WORKOUT".equals(a.getCategory()) || a.getMuscleGroupHint() == null) continue;
            for (ScheduleCompletion yc : yestComps) {
                if ("COMPLETED".equals(yc.getStatus()) && yc.getMuscleGroup() != null
                        && yc.getMuscleGroup().equalsIgnoreCase(a.getMuscleGroupHint())) {
                    warnings.add("Recovery check: '" + a.getMuscleGroupHint()
                            + "' was trained yesterday. Consider mobility, walking, or a different muscle group today.");
                }
            }
        }
        return warnings;
    }

    private List<ScheduleActivity.SubItem> parseSubItems(List<?> subs) {
        List<ScheduleActivity.SubItem> out = new ArrayList<>();
        for (Object obj : subs) {
            if (obj instanceof Map<?, ?> m) {
                String title = str(m.get("title"));
                if (title.isBlank()) continue;
                ScheduleActivity.SubItem si = new ScheduleActivity.SubItem();
                si.setKey(blankTo(str(m.get("key")), UUID.randomUUID().toString().substring(0, 8)));
                si.setTitle(title);
                si.setCategory(blankTo(str(m.get("category")).toUpperCase(Locale.ROOT), "LEARNING"));
                si.setDurationMinutes(clampInt(m.get("durationMinutes"), 15, 1, 180));
                si.setXpReward(clampXp(m.get("xpReward"), defaultXpForCategory(si.getCategory())));
                si.setEnabled(m.get("enabled") == null || Boolean.TRUE.equals(m.get("enabled")));
                out.add(si);
            }
        }
        return out;
    }

    private long defaultXpForCategory(String cat) {
        return switch (cat) {
            case "MEDITATION" -> 3L;
            case "READING" -> 5L;
            case "PODCAST" -> 3L;
            case "GOV_PREP" -> 10L;
            case "WORKOUT" -> 8L;
            case "COLLEGE_STUDY", "COLLEGE_WRITING", "APTITUDE", "REVISION" -> 6L;
            case "YOUTUBE", "PERSONAL_DEVELOPMENT" -> 5L;
            case "LEARNING", "SKILL_DEVELOPMENT" -> 6L;
            case "TECHNICAL_LEARNING", "PROGRAMMING", "CYBERSECURITY" -> 8L;
            case "PHARMACY_WORK" -> 5L;
            default -> 0L;
        };
    }

    private boolean isTimeInsideWindow(int nowMin, String start, String end) {
        int s = toMinutes(start);
        int e = toMinutes(end);
        if (e > s) return nowMin >= s && nowMin < e;
        return nowMin >= s || nowMin < e;
    }

    private int toMinutes(String hhmm) {
        LocalTime t = parseTime(hhmm);
        return t.getHour() * 60 + t.getMinute();
    }

    private LocalTime parseTime(String hhmm) {
        try { return LocalTime.parse(hhmm.trim(), TIME_FMT); } catch (Exception e) { return LocalTime.MIDNIGHT; }
    }

    private String validateTime(String raw, String field) {
        try {
            LocalTime t = LocalTime.parse(raw.trim(), TIME_FMT);
            return t.format(TIME_FMT);
        } catch (Exception e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, field + " must use 24-hour HH:mm format");
        }
    }

    private LocalDate parseDateOrDefault(String raw, LocalDate fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try { return LocalDate.parse(raw.trim()); } catch (Exception e) { return fallback; }
    }

    private long clampXp(Object v, long fallback) {
        if (v == null || v.toString().isBlank()) return fallback;
        try { return Math.max(0L, Math.min(50L, Long.parseLong(v.toString()))); } catch (Exception e) { return fallback; }
    }

    private int clampInt(Object v, int fallback, int min, int max) {
        if (v == null || v.toString().isBlank()) return fallback;
        try { return Math.max(min, Math.min(max, Integer.parseInt(v.toString()))); } catch (Exception e) { return fallback; }
    }

    private String str(Object o) { return o == null ? "" : o.toString().trim(); }
    private String blankTo(String s, String fb) { return (s == null || s.isBlank()) ? fb : s; }
    private String blankToNull(String s) { return (s == null || s.isBlank()) ? null : s; }
}
