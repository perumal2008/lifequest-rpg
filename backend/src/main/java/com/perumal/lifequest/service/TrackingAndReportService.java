package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.CharacterAttribute;
import com.perumal.lifequest.model.DailyLog;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.Mission;
import com.perumal.lifequest.model.MissionCompletion;
import com.perumal.lifequest.model.MonthlyReport;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.model.UserAchievement;
import com.perumal.lifequest.model.UserSkill;
import com.perumal.lifequest.model.WeeklyReport;
import com.perumal.lifequest.model.WorkoutRecord;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.repository.CharacterAttributeRepository;
import com.perumal.lifequest.repository.DailyLogRepository;
import com.perumal.lifequest.repository.MissionCompletionRepository;
import com.perumal.lifequest.repository.MissionRepository;
import com.perumal.lifequest.repository.MonthlyReportRepository;
import com.perumal.lifequest.repository.PlayerProfileRepository;
import com.perumal.lifequest.repository.UserAchievementRepository;
import com.perumal.lifequest.repository.UserSkillRepository;
import com.perumal.lifequest.repository.WeeklyReportRepository;
import com.perumal.lifequest.repository.WorkoutRecordRepository;
import com.perumal.lifequest.repository.XpTransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TrackingAndReportService {

    private final DailyLogRepository dailyLogRepository;
    private final WeeklyReportRepository weeklyReportRepository;
    private final MonthlyReportRepository monthlyReportRepository;
    private final PlayerProfileRepository profileRepository;
    private final MissionRepository missionRepository;
    private final MissionCompletionRepository completionRepository;
    private final XpTransactionRepository xpRepository;
    private final CharacterAttributeRepository attributeRepository;
    private final UserSkillRepository userSkillRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final WorkoutRecordRepository workoutRepository;
    private final MissionEngineService missionEngineService;
    private final NotificationService notificationService;

    public TrackingAndReportService(DailyLogRepository dailyLogRepository,
                                    WeeklyReportRepository weeklyReportRepository,
                                    MonthlyReportRepository monthlyReportRepository,
                                    PlayerProfileRepository profileRepository,
                                    MissionRepository missionRepository,
                                    MissionCompletionRepository completionRepository,
                                    XpTransactionRepository xpRepository,
                                    CharacterAttributeRepository attributeRepository,
                                    UserSkillRepository userSkillRepository,
                                    UserAchievementRepository userAchievementRepository,
                                    WorkoutRecordRepository workoutRepository,
                                    MissionEngineService missionEngineService,
                                    NotificationService notificationService) {
        this.dailyLogRepository = dailyLogRepository;
        this.weeklyReportRepository = weeklyReportRepository;
        this.monthlyReportRepository = monthlyReportRepository;
        this.profileRepository = profileRepository;
        this.missionRepository = missionRepository;
        this.completionRepository = completionRepository;
        this.xpRepository = xpRepository;
        this.attributeRepository = attributeRepository;
        this.userSkillRepository = userSkillRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.workoutRepository = workoutRepository;
        this.missionEngineService = missionEngineService;
        this.notificationService = notificationService;
    }

    public Map<String, Object> startDay(String userId) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        String cycleKey = today.toString();

        PlayerProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Player profile not found"));

        DailyLog dailyLog = dailyLogRepository.findByUserIdAndLogDate(userId, today).orElseGet(() -> {
            DailyLog d = new DailyLog();
            d.setUserId(userId);
            d.setLogDate(today);
            d.setDayStartedAt(Instant.now());
            return d;
        });

        List<Mission> todaysMissions = missionRepository.findByUserIdAndCycleDateKey(userId, cycleKey);
        if (todaysMissions.isEmpty()) {
            int availMins = profile.getAvailableDailyMinutes() != null ? profile.getAvailableDailyMinutes() : 90;
            String primaryInterest = !profile.getTechnicalInterests().isEmpty()
                    ? profile.getTechnicalInterests().get(0) : "Core Technical Skill";
            String academicFocus = !profile.getAcademicGoals().isEmpty()
                    ? profile.getAcademicGoals().get(0) : "Core Subject Revision";

            Enums.MissionDifficulty diff = profile.getPreferredMissionDifficulty() != null
                    && profile.getPreferredMissionDifficulty() != Enums.MissionDifficulty.ADAPTIVE
                    ? profile.getPreferredMissionDifficulty() : Enums.MissionDifficulty.MEDIUM;

            List<Mission> created = new ArrayList<>();
            created.add(missionEngineService.createMission(userId, new RpgDtos.CreateMissionRequest(
                    "Focused Deep Study: " + academicFocus,
                    Enums.MissionCategory.DAILY,
                    "Execute a distraction-free study block producing written notes or solved problems.",
                    Enums.MissionDifficulty.EASY,
                    "Complete 1 focused learning session with concrete written output",
                    List.of("Silence distractions", "Study active topic", "Write 5+ summary bullet points or solved solutions"),
                    Math.min(45, Math.max(25, availMins / 2)),
                    Enums.ActivityCategory.STUDY,
                    Enums.AttributeKey.ACADEMIC_INTELLIGENCE,
                    "Written study summary or solved practice questions",
                    "Paste summary notes or solved exercise count",
                    today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                    20L
            ), false, "Generated by START DAY based on academic goals and available daily time", cycleKey));

            created.add(missionEngineService.createMission(userId, new RpgDtos.CreateMissionRequest(
                    "Applied Practice: " + primaryInterest,
                    Enums.MissionCategory.DAILY,
                    "Build code, solve a practical challenge, or complete a lab in " + primaryInterest + ".",
                    diff,
                    "Produce tangible verified technical work",
                    List.of("Define concrete target", "Implement or solve without passive video-only watching", "Verify output"),
                    Math.min(60, Math.max(30, availMins / 2)),
                    Enums.ActivityCategory.PROGRAMMING,
                    Enums.AttributeKey.PROGRAMMING_SKILLS,
                    "Working implementation, test pass, or solved challenge",
                    "Describe solution, commit/output, and key learning outcome",
                    today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                    30L
            ), false, "Generated by START DAY from technical interests", cycleKey));

            todaysMissions = created;
            dailyLog.setGeneratedMissionIds(created.stream().map(Mission::getId).toList());
            long targetXp = created.stream().mapToLong(Mission::getXpReward).sum();
            dailyLog.setDailyXpTarget(targetXp);
            dailyLogRepository.save(dailyLog);
        }

        List<Mission> pendingMissions = missionRepository.findByUserIdAndStatus(userId, Enums.MissionStatus.ACTIVE);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("dailyLog", dailyLog);
        response.put("todaysMissions", todaysMissions);
        response.put("activeMissions", pendingMissions);
        response.put("message", "Day started. Complete missions with real evidence to earn XP.");
        return response;
    }

    public Map<String, Object> updateDayView(String userId) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        DailyLog dailyLog = dailyLogRepository.findByUserIdAndLogDate(userId, today).orElse(null);
        List<Mission> activeOrAvailable = missionRepository.findByUserId(userId).stream()
                .filter(m -> m.getStatus() == Enums.MissionStatus.ACTIVE || m.getStatus() == Enums.MissionStatus.AVAILABLE)
                .toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("dailyLog", dailyLog);
        res.put("actionableMissions", activeOrAvailable);
        res.put("instruction", "Select a mission and submit completion evidence + learning outcome to record XP.");
        return res;
    }

    public DailyLog endDay(String userId, RpgDtos.DayEndRequest req) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        Instant start = today.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        DailyLog dailyLog = dailyLogRepository.findByUserIdAndLogDate(userId, today).orElseGet(() -> {
            DailyLog d = new DailyLog();
            d.setUserId(userId);
            d.setLogDate(today);
            d.setDayStartedAt(start);
            return d;
        });

        long xpToday = xpRepository.findByUserIdAndCompletionTimestampBetween(userId, start, end)
                .stream().mapToLong(XpTransaction::getXpAmount).sum();

        List<Mission> cycleMissions = missionRepository.findByUserIdAndCycleDateKey(userId, today.toString());
        List<String> completedIds = cycleMissions.stream()
                .filter(m -> m.getStatus() == Enums.MissionStatus.COMPLETED)
                .map(Mission::getId)
                .toList();
        List<String> missedIds = cycleMissions.stream()
                .filter(m -> m.getStatus() != Enums.MissionStatus.COMPLETED && m.getStatus() != Enums.MissionStatus.CANCELLED)
                .map(Mission::getId)
                .toList();

        dailyLog.setXpEarned(xpToday);
        dailyLog.setCompletedMissionIds(completedIds);
        dailyLog.setMissedMissionIds(missedIds);
        dailyLog.setDayEndedAt(Instant.now());
        if (req != null && req.productivityRating() != null) {
            dailyLog.setProductivityRating(req.productivityRating());
        } else {
            int autoScore = cycleMissions.isEmpty() ? (xpToday > 0 ? 7 : 4)
                    : Math.max(2, Math.min(10, (int) Math.round((completedIds.size() * 10.0) / cycleMissions.size())));
            dailyLog.setProductivityRating(autoScore);
        }
        dailyLog.setSummaryNotes(req != null && req.summaryNotes() != null ? req.summaryNotes().trim() : "");

        List<String> suggestions = new ArrayList<>();
        if (xpToday == 0) {
            suggestions.add("Zero verified XP logged today. Start tomorrow with one 25-minute small mission to restore momentum.");
        } else {
            suggestions.add("Earned " + xpToday + " verified XP today across " + completedIds.size() + " completed daily mission(s).");
        }
        if (!missedIds.isEmpty()) {
            suggestions.add("Review " + missedIds.size() + " unfinished mission(s) and split large tasks into smaller blocks.");
        }

        List<String> tomorrowPriorities = new ArrayList<>();
        missionRepository.findByUserIdAndStatus(userId, Enums.MissionStatus.ACTIVE).stream()
                .limit(3)
                .forEach(m -> tomorrowPriorities.add("Complete active mission: " + m.getTitle()));
        if (tomorrowPriorities.isEmpty()) {
            tomorrowPriorities.add("Run START DAY to calibrate tomorrow's study and skill quests.");
        }

        dailyLog.setImprovementSuggestions(suggestions);
        dailyLog.setTomorrowPriorities(tomorrowPriorities);
        return dailyLogRepository.save(dailyLog);
    }

    public DailyLog getDailyLog(String userId, LocalDate date) {
        LocalDate target = date != null ? date : LocalDate.now(ZoneOffset.UTC);
        return dailyLogRepository.findByUserIdAndLogDate(userId, target).orElse(null);
    }

    public WeeklyReport generateOrGetWeeklyReport(String userId) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        Instant startInstant = weekStart.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant endInstant = weekEnd.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<XpTransaction> txs = xpRepository.findByUserIdAndCompletionTimestampBetween(userId, startInstant, endInstant);
        long xpEarned = txs.stream().mapToLong(XpTransaction::getXpAmount).sum();

        List<MissionCompletion> completions = completionRepository.findByUserIdAndCompletedAtBetween(userId, startInstant, endInstant);
        int completedCount = completions.size();
        int missedCount = (int) missionRepository.findByUserId(userId).stream()
                .filter(m -> m.getDueDate() != null
                        && !m.getDueDate().isBefore(startInstant)
                        && m.getDueDate().isBefore(endInstant)
                        && m.getStatus() != Enums.MissionStatus.COMPLETED
                        && m.getStatus() != Enums.MissionStatus.CANCELLED)
                .count();

        int denom = completedCount + missedCount;
        double rate = denom == 0 ? 0.0 : Math.round((completedCount * 1000.0) / denom) / 10.0;

        long activeDays = txs.stream()
                .map(t -> t.getCompletionTimestamp().atZone(ZoneOffset.UTC).toLocalDate())
                .distinct()
                .count();

        int workoutsCompleted = workoutRepository
                .findByUserIdAndRecordTypeAndStatusAndCompletedAtBetween(
                        userId, "WORKOUT_MISSION", Enums.WorkoutStatus.COMPLETED, startInstant, endInstant)
                .size();

        Map<String, Long> domainBreakdown = new LinkedHashMap<>();
        for (XpTransaction tx : txs) {
            String cat = tx.getActivityCategory() != null ? tx.getActivityCategory().name() : "OTHER";
            domainBreakdown.merge(cat, tx.getXpAmount(), Long::sum);
        }

        String topDomain = domainBreakdown.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> e.getKey() + " (" + e.getValue() + " XP)")
                .orElse("No verified XP recorded yet this week");

        String weakestAttr = attributeRepository.findByUserIdOrderByAttributeKeyAsc(userId).stream()
                .filter(a -> a.getCurrentScore() != null)
                .min(Comparator.comparingInt(CharacterAttribute::getCurrentScore))
                .map(a -> a.getDisplayName() + " (" + a.getCurrentScore() + "/100)")
                .orElse("Attributes unassessed (UNKNOWN)");

        String rating;
        if (xpEarned == 0) rating = "Unstarted / No Verified Activity";
        else if (rate >= 80 && activeDays >= 5) rating = "A — Strong Consistent Execution";
        else if (rate >= 55 && activeDays >= 3) rating = "B — Solid Progress";
        else rating = "C — Needs Consistency Calibration";

        List<String> nextWeek = List.of(
                "Target at least " + Math.max(3, (int) activeDays + 1) + " active verified XP days next week.",
                "Address weakest area: " + weakestAttr,
                workoutsCompleted == 0 ? "Complete fitness readiness & log at least 2 safe workouts." : "Maintain weekly physical workout cadence."
        );

        WeeklyReport report = weeklyReportRepository.findByUserIdAndWeekStartDate(userId, weekStart)
                .orElseGet(WeeklyReport::new);
        report.setUserId(userId);
        report.setWeekStartDate(weekStart);
        report.setWeekEndDate(weekEnd);
        report.setXpEarned(xpEarned);
        report.setMissionsCompleted(completedCount);
        report.setMissionsMissed(missedCount);
        report.setCompletionRate(rate);
        report.setConsistencyDays((int) activeDays);
        report.setWorkoutsCompleted(workoutsCompleted);
        report.setDomainBreakdown(domainBreakdown);
        report.setBiggestImprovement(topDomain);
        report.setWeakestArea(weakestAttr);
        report.setPerformanceRating(rating);
        report.setNextWeekRecommendations(nextWeek);
        report.setGeneratedAt(Instant.now());

        WeeklyReport saved = weeklyReportRepository.save(report);
        notificationService.notifyIfEnabled(
                userId,
                Enums.NotificationType.WEEKLY_REPORT,
                "Weekly Report Ready (" + weekStart + ")",
                "Earned " + xpEarned + " XP across " + completedCount + " mission(s). Rating: " + rating,
                "/analytics"
        );
        return saved;
    }

    public MonthlyReport generateOrGetMonthlyReport(String userId) {
        YearMonth ym = YearMonth.now(ZoneOffset.UTC);
        Instant start = ym.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = ym.plusMonths(1).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<XpTransaction> txs = xpRepository.findByUserIdAndCompletionTimestampBetween(userId, start, end);
        long xpEarned = txs.stream().mapToLong(XpTransaction::getXpAmount).sum();
        int goalsCompleted = completionRepository.findByUserIdAndCompletedAtBetween(userId, start, end).size();
        int goalsMissed = (int) missionRepository.findByUserId(userId).stream()
                .filter(m -> m.getDueDate() != null
                        && !m.getDueDate().isBefore(start)
                        && m.getDueDate().isBefore(end)
                        && m.getStatus() != Enums.MissionStatus.COMPLETED
                        && m.getStatus() != Enums.MissionStatus.CANCELLED)
                .count();
        int skillsUnlocked = userSkillRepository.findByUserIdAndUnlockedAtBetween(userId, start, end).size();
        int achievementsUnlocked = userAchievementRepository.findByUserIdAndUnlockedAtBetween(userId, start, end).size();
        int workoutsCompleted = workoutRepository
                .findByUserIdAndRecordTypeAndStatusAndCompletedAtBetween(
                        userId, "WORKOUT_MISSION", Enums.WorkoutStatus.COMPLETED, start, end)
                .size();

        List<String> attrDeltas = new ArrayList<>();
        for (CharacterAttribute attr : attributeRepository.findByUserIdOrderByAttributeKeyAsc(userId)) {
            for (CharacterAttribute.AttributeDelta delta : attr.getImprovementHistory()) {
                if (delta.getAssessedAt() != null && !delta.getAssessedAt().isBefore(start) && delta.getAssessedAt().isBefore(end)) {
                    attrDeltas.add(attr.getDisplayName() + ": "
                            + (delta.getFromScore() == null ? "UNKNOWN" : delta.getFromScore())
                            + " -> " + delta.getToScore());
                }
            }
        }

        long careerXp = txs.stream()
                .filter(t -> t.getActivityCategory() == Enums.ActivityCategory.CAREER
                        || t.getActivityCategory() == Enums.ActivityCategory.INTERVIEW
                        || t.getActivityCategory() == Enums.ActivityCategory.PROJECT)
                .mapToLong(XpTransaction::getXpAmount).sum();
        long academicXp = txs.stream()
                .filter(t -> t.getActivityCategory() == Enums.ActivityCategory.STUDY
                        || t.getActivityCategory() == Enums.ActivityCategory.ASSIGNMENT
                        || t.getActivityCategory() == Enums.ActivityCategory.BOOK_NOTES)
                .mapToLong(XpTransaction::getXpAmount).sum();

        MonthlyReport report = monthlyReportRepository.findByUserIdAndMonthKey(userId, ym.toString())
                .orElseGet(MonthlyReport::new);
        report.setUserId(userId);
        report.setMonthKey(ym.toString());
        report.setXpEarned(xpEarned);
        report.setLevelsGained((int) (xpEarned / 500L));
        report.setSkillsUnlocked(skillsUnlocked);
        report.setAchievementsUnlocked(achievementsUnlocked);
        report.setGoalsCompleted(goalsCompleted);
        report.setGoalsMissed(goalsMissed);
        report.setWorkoutsCompleted(workoutsCompleted);
        report.setAttributeDeltas(attrDeltas);
        report.setCareerReadinessSummary("Verified Career/Project XP this month: " + careerXp + " XP.");
        report.setAcademicSummary("Verified Academic/Study XP this month: " + academicXp + " XP.");
        report.setFitnessSummary("Completed " + workoutsCompleted + " verified fitness session(s) this month.");
        report.setNextMonthRoadmap(List.of(
                "Unlock 2 next-tier Skill Tree nodes with practical verification.",
                "Complete at least 1 Boss Battle practical project milestone.",
                "Log weekly reviews honestly to track real attribute progression."
        ));
        report.setGeneratedAt(Instant.now());

        return monthlyReportRepository.save(report);
    }

    public Map<String, Object> getAnalytics(String userId) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        List<Map<String, Object>> last14Days = new ArrayList<>();
        List<XpTransaction> allTx = xpRepository.findByUserIdOrderByCompletionTimestampDesc(userId);

        for (int i = 13; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            long dayXp = allTx.stream()
                    .filter(t -> t.getCompletionTimestamp() != null
                            && t.getCompletionTimestamp().atZone(ZoneOffset.UTC).toLocalDate().equals(date))
                    .mapToLong(XpTransaction::getXpAmount)
                    .sum();
            Map<String, Object> pt = new LinkedHashMap<>();
            pt.put("date", date.toString());
            pt.put("xp", dayXp);
            last14Days.add(pt);
        }

        Map<String, Long> missionStatusCounts = new LinkedHashMap<>();
        for (Enums.MissionStatus st : Enums.MissionStatus.values()) {
            missionStatusCounts.put(st.name(), missionRepository.countByUserIdAndStatus(userId, st));
        }

        Map<String, Long> categoryXp = new LinkedHashMap<>();
        for (XpTransaction tx : allTx) {
            String cat = tx.getActivityCategory() != null ? tx.getActivityCategory().name() : "OTHER";
            categoryXp.merge(cat, tx.getXpAmount(), Long::sum);
        }

        List<CharacterAttribute> attrs = attributeRepository.findByUserIdOrderByAttributeKeyAsc(userId);
        long assessedCount = attrs.stream().filter(a -> a.getCurrentScore() != null).count();

        Map<String, Object> analytics = new LinkedHashMap<>();
        analytics.put("xpTrend14Days", last14Days);
        analytics.put("missionStatusCounts", missionStatusCounts);
        analytics.put("categoryXpBreakdown", categoryXp);
        analytics.put("assessedAttributesCount", assessedCount);
        analytics.put("unknownAttributesCount", attrs.size() - assessedCount);
        analytics.put("recentDailyLogs", dailyLogRepository.findByUserIdOrderByLogDateDesc(userId).stream().limit(14).toList());
        return analytics;
    }
}
