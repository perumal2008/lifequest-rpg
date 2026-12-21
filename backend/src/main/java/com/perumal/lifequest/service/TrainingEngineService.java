package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.PersonalRecord;
import com.perumal.lifequest.model.PhysicalProgressState;
import com.perumal.lifequest.model.PlayerResourceStatus;
import com.perumal.lifequest.model.TrainingSession;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.repository.PersonalRecordRepository;
import com.perumal.lifequest.repository.PhysicalProgressStateRepository;
import com.perumal.lifequest.repository.PlayerResourceStatusRepository;
import com.perumal.lifequest.repository.ScheduleActivityRepository;
import com.perumal.lifequest.repository.TrainingSessionRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndReplaceOptions;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class TrainingEngineService {

    public static final List<String> PUSH_LADDER = List.of(
            "Wall Push-Ups",
            "High Incline Push-Ups",
            "Low Incline Push-Ups",
            "Knee Push-Ups",
            "Standard Push-Ups",
            "Decline Push-Ups",
            "Diamond / Archer Push-Ups"
    );

    public static final List<String> SQUAT_LADDER = List.of(
            "Supported Squats",
            "Bodyweight Squats",
            "Slow-Tempo Squats (3s down)",
            "Reverse Lunges",
            "Split Squats",
            "Bulgarian Split Squats (stable support)",
            "Single-Leg Squat Progression"
    );

    public static final List<String> PULL_LADDER_BAR = List.of(
            "Scapular Control Hangs / Slides",
            "Assisted Pull-Ups",
            "Controlled Pull-Up Negatives",
            "Standard Pull-Ups",
            "Pull-Ups (Added Volume)",
            "Slow-Tempo / L-Sit Pull-Up Progression"
    );
    public static final List<String> CORE_LADDER = List.of(
            "Knee / Elevated Plank",
            "Forearm Plank",
            "Knee Side Plank",
            "Bent-Knee Hollow Hold"
    );
    private static final List<String> DIFFICULTY_TIERS =
            List.of("BEGINNER", "INTERMEDIATE", "ADVANCED", "EXPERT", "IMPOSSIBLE");
    private static final List<String> WEEKDAYS =
            List.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY");
    private static final List<String> SECTORS =
            List.of("PUSH", "PULL", "LEGS", "CORE", "FULL_BODY", "CARDIO", "RECOVERY", "REST");
    private static final List<String> EQUIPMENT =
            List.of("PULLUP_BAR", "STABLE_CHAIR", "MAT", "RESISTANCE_BAND", "DUMBBELLS");
    private static final ZoneId TRAINING_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter SCHEDULE_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final long WARMUP_XP = 5L;
    private static final long COMPLETED_EXERCISE_XP = 5L;
    private static final long VERIFIED_PR_XP = 20L;

    private static final List<String> WEEKLY_TEMPLATE = List.of(
            "MONDAY:PUSH:Chest, Shoulders, Triceps & Core",
            "TUESDAY:LOWER_BODY:Quadriceps, Hamstrings, Glutes & Calves",
            "WEDNESDAY:PULL_BACK:Back, Rear Shoulders, Biceps, Grip & Posture",
            "THURSDAY:ACTIVE_RECOVERY:Walking, Mobility & Light Stretching",
            "FRIDAY:FULL_BODY:Push, Lower Body, Core & Conditioning",
            "SATURDAY:REST:Recovery",
            "SUNDAY:REST:Rest, Gentle Walk & Weekly Recovery Review"
    );

    private final PhysicalProgressStateRepository stateRepository;
    private final TrainingSessionRepository sessionRepository;
    private final PersonalRecordRepository prRepository;
    private final PlayerResourceStatusRepository resourceRepository;
    private final ScheduleActivityRepository scheduleActivityRepository;
    private final XpLedgerService xpLedgerService;
    private final PlayerProfileService playerProfileService;
    private final AchievementService achievementService;
    private final AuditLogService auditLogService;
    private final MongoTemplate mongoTemplate;

    public TrainingEngineService(PhysicalProgressStateRepository stateRepository,
                                 TrainingSessionRepository sessionRepository,
                                 PersonalRecordRepository prRepository,
                                 PlayerResourceStatusRepository resourceRepository,
                                 ScheduleActivityRepository scheduleActivityRepository,
                                 XpLedgerService xpLedgerService,
                                 PlayerProfileService playerProfileService,
                                 AchievementService achievementService,
                                 AuditLogService auditLogService,
                                 MongoTemplate mongoTemplate) {
        this.stateRepository = stateRepository;
        this.sessionRepository = sessionRepository;
        this.prRepository = prRepository;
        this.resourceRepository = resourceRepository;
        this.scheduleActivityRepository = scheduleActivityRepository;
        this.xpLedgerService = xpLedgerService;
        this.playerProfileService = playerProfileService;
        this.achievementService = achievementService;
        this.auditLogService = auditLogService;
        this.mongoTemplate = mongoTemplate;
    }

    public PhysicalProgressState getOrCreateState(String userId) {
        return stateRepository.findByUserId(userId).orElseGet(() -> {
            PhysicalProgressState s = new PhysicalProgressState();
            s.setUserId(userId);
            s.setUpdatedAt(Instant.now());
            try {
                return stateRepository.save(s);
            } catch (DuplicateKeyException ignored) {
                return stateRepository.findByUserId(userId).orElse(s);
            }
        });
    }

    public Map<String, Object> getDashboard(String userId) {
        PhysicalProgressState state = getOrCreateState(userId);
        TrainingSession today = getOrGenerateTodaySession(userId, state, LocalDate.now(TRAINING_ZONE));
        Query historySummaryQ = new Query(Criteria.where("userId").is(userId));
        historySummaryQ.fields().include("status").include("totalXpEarned").include("focusType").include("sessionDate");
        List<TrainingSession> history = mongoTemplate.find(historySummaryQ, TrainingSession.class);
        List<PersonalRecord> prs = prRepository.findByUserIdOrderByAchievedAtDesc(userId);
        long totalWorkoutXp = history.stream().mapToLong(TrainingSession::getTotalXpEarned).sum();

        List<Map<String, String>> calendar = getDashboardCalendar(state, today.getSessionDate());

        Map<String, Object> ladders = new LinkedHashMap<>();
        ladders.put("push", Map.of("currentStage", state.getPushStage(), "steps", PUSH_LADDER));
        ladders.put("squat", Map.of("currentStage", state.getSquatStage(), "steps", SQUAT_LADDER));
        ladders.put("core", Map.of("currentStage", state.getCoreStage(), "steps", CORE_LADDER));
        ladders.put("pull", Map.of(
                "currentStage", state.getPullStage(),
                "hasSafePullupBar", state.isHasSafePullupBar(),
                "steps", PULL_LADDER_BAR
        ));

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("todaySession", today);
        res.put("progressState", state);
        res.put("weeklyCalendar", calendar);
        res.put("ladders", ladders);
        res.put("personalRecords", prs);
        res.put("historyCount", history.size());
        res.put("completedSessionsCount", history.stream().filter(s -> "COMPLETED".equals(s.getStatus())).count());
        long completedTrainingSessions = history.stream()
                .filter(s -> "COMPLETED".equals(s.getStatus()))
                .filter(s -> !isRecoveryFocus(s.getFocusType()))
                .count();
        LocalDate currentDate = LocalDate.now(TRAINING_ZONE);
        LocalDate weekStart = currentDate.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate monthStart = currentDate.withDayOfMonth(1);
        long weeklyWorkoutCount = history.stream()
                .filter(s -> "COMPLETED".equals(s.getStatus()) && !isRecoveryFocus(s.getFocusType()))
                .filter(s -> s.getSessionDate() != null && !s.getSessionDate().isBefore(weekStart)
                        && !s.getSessionDate().isAfter(currentDate))
                .count();
        long monthlyWorkoutCount = history.stream()
                .filter(s -> "COMPLETED".equals(s.getStatus()) && !isRecoveryFocus(s.getFocusType()))
                .filter(s -> s.getSessionDate() != null && !s.getSessionDate().isBefore(monthStart)
                        && !s.getSessionDate().isAfter(currentDate))
                .count();
        res.put("completedTrainingSessionsCount", completedTrainingSessions);
        res.put("weeklyWorkoutCount", weeklyWorkoutCount);
        res.put("monthlyWorkoutCount", monthlyWorkoutCount);
        boolean hasLimitations = state.getLimitations() != null
                && !state.getLimitations().isBlank()
                && !state.getLimitations().equalsIgnoreCase("None")
                && !state.getLimitations().equalsIgnoreCase("None reported");
        PlayerResourceStatus resources = resourceRepository.findByUserId(userId).orElse(null);
        boolean recoveryReady = resources == null
                || ((resources.getPhysicalFatigue() == null || resources.getPhysicalFatigue() < 75)
                && (resources.getRecoveryFeeling() == null || resources.getRecoveryFeeling() > 30));
        res.put("impossibleChallengeUnlocked",
                "ADVANCED".equalsIgnoreCase(state.getTrainingStage())
                        && completedTrainingSessions >= 12 && !hasLimitations && recoveryReady);
        res.put("totalWorkoutXp", totalWorkoutXp);
        res.put("stats", playerProfileService.getStats(userId));
        return res;
    }

    public Map<String, Object> saveAssessment(String userId, Map<String, Object> req) {
        PhysicalProgressState state = getOrCreateState(userId);
        List<String> equipment = parseEquipment(req, state);
        state.setAvailableEquipment(equipment);
        String equipmentPreference = req.get("equipmentPreference") == null
                ? (equipment.isEmpty() ? "NO_EQUIPMENT" : "MINIMAL")
                : req.get("equipmentPreference").toString().trim().toUpperCase(Locale.ROOT);
        if (!List.of("NO_EQUIPMENT", "MINIMAL", "EQUIPMENT_BASED").contains(equipmentPreference)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Choose No equipment, Minimal equipment, or Equipment-based.");
        }
        if ("NO_EQUIPMENT".equals(equipmentPreference) && !equipment.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "No-equipment mode cannot include equipment selections.");
        }
        if (!"NO_EQUIPMENT".equals(equipmentPreference) && equipment.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Select at least one item for this equipment preference.");
        }
        if ("MINIMAL".equals(equipmentPreference) && equipment.contains("DUMBBELLS")) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Dumbbells require the Equipment-based preference.");
        }
        state.setEquipmentPreference(equipmentPreference);
        state.setHasSafePullupBar(equipment.contains("PULLUP_BAR"));
        state.setHasStableChair(equipment.contains("STABLE_CHAIR"));
        state.setHasMat(equipment.contains("MAT"));
        if (req.get("availableDaysPerWeek") != null) {
            state.setAvailableDaysPerWeek(Math.max(3, Math.min(7, parseInt(req.get("availableDaysPerWeek"), 4))));
        }
        if (req.get("availableMinutesPerDay") != null) {
            state.setAvailableMinutesPerDay(Math.max(10, Math.min(120, parseInt(req.get("availableMinutesPerDay"), 30))));
        }
        if (req.get("trainingGoals") != null) {
            state.setTrainingGoals(req.get("trainingGoals").toString().trim());
        }
        state.setLimitations(req.get("limitations") != null && !req.get("limitations").toString().isBlank()
                ? req.get("limitations").toString().trim() : "None reported");

        Integer pushups = parseIntOrNull(req.get("baselinePushups"));
        Integer squats = parseIntOrNull(req.get("baselineSquats"));
        Integer plank = parseIntOrNull(req.get("baselinePlankSeconds"));
        Integer walk = parseIntOrNull(req.get("baselineWalkMinutes"));
        state.setBaselinePushups(pushups);
        state.setBaselineSquats(squats);
        state.setBaselinePlankSeconds(plank);
        state.setBaselineWalkMinutes(walk);

        // Determine safe starting stage from honest submaximal baseline (never auto-jump to ADVANCED)
        String requestedStage = req.get("trainingStage") != null
                ? req.get("trainingStage").toString().trim().toUpperCase(Locale.ROOT) : "FOUNDATION";
        int pushStage = 1;
        int squatStage = 1;
        int coreStage = 1;
        String stage = "FOUNDATION";

        if (pushups != null) {
            if (pushups >= 20) { pushStage = 5; stage = "INTERMEDIATE"; }
            else if (pushups >= 10) { pushStage = 5; stage = "BEGINNER"; }
            else if (pushups >= 5) { pushStage = 4; stage = "BEGINNER"; }
            else if (pushups >= 1) { pushStage = 2; stage = "FOUNDATION"; }
        } else if ("BEGINNER".equals(requestedStage)) {
            pushStage = 2; stage = "BEGINNER";
        } else if ("INTERMEDIATE".equals(requestedStage)) {
            pushStage = 4; stage = "INTERMEDIATE";
        }

        if (squats != null) {
            if (squats >= 25) squatStage = 4;
            else if (squats >= 15) squatStage = 2;
            else squatStage = 1;
        }
        if (plank != null) {
            if (plank >= 60) coreStage = 3;
            else if (plank >= 30) coreStage = 2;
            else coreStage = 1;
        }

        boolean hasLimits = !state.getLimitations().equalsIgnoreCase("None reported")
                && !state.getLimitations().equalsIgnoreCase("None");
        if (hasLimits && "INTERMEDIATE".equals(stage)) {
            stage = "BEGINNER";
            pushStage = Math.min(pushStage, 3);
            squatStage = Math.min(squatStage, 2);
        }

        boolean firstTime = !state.isBaselineCompleted();
        state.setTrainingStage(stage);
        state.setPushStage(pushStage);
        state.setSquatStage(squatStage);
        state.setCoreStage(coreStage);
        state.setBaselineCompleted(true);
        state.setUpdatedAt(Instant.now());
        state.getProgressionLog().add(0, LocalDate.now(TRAINING_ZONE) + ": Calibrated to " + stage + " (Push S" + pushStage + ", Squat S" + squatStage + ")");
        PhysicalProgressState saved = stateRepository.save(state);

        // Award one-time +15 XP for completing honest baseline assessment
        XpTransaction tx = null;
        if (firstTime) {
            tx = xpLedgerService.awardVerifiedXp(
                    userId, null, saved.getId(), Enums.ActivityCategory.FITNESS, 15L,
                    "Completed baseline home fitness assessment (" + stage + ")",
                    "FA:" + userId,
                    "Fitness Baseline Assessment Completed"
            );
        }

        // Regenerate today's session ONLY if NOT_STARTED so user immediately gets tailored plan
        LocalDate todayDate = LocalDate.now(TRAINING_ZONE);
        sessionRepository.findByUserIdAndSessionDate(userId, todayDate).ifPresent(existing -> {
            if ("NOT_STARTED".equals(existing.getStatus())) {
                sessionRepository.delete(existing);
            }
        });
        TrainingSession refreshedToday = getOrGenerateTodaySession(userId, saved, todayDate);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("progressState", saved);
        out.put("todaySession", refreshedToday);
        out.put("xpAwarded", tx != null ? tx.getXpAmount() : 0L);
        out.put("stats", playerProfileService.getStats(userId));
        return out;
    }

    public TrainingSession selectToday(String userId, RpgDtos.TrainingSelectionRequest req) {
        String sector = req.sector().trim().toUpperCase(Locale.ROOT);
        String focus = switch (sector) {
            case "PUSH" -> "PUSH";
            case "PULL" -> "PULL_BACK";
            case "LEGS" -> "LOWER_BODY";
            case "CORE" -> "CORE";
            case "FULL_BODY" -> "FULL_BODY";
            case "CARDIO" -> "CARDIO_CORE";
            case "RECOVERY" -> "ACTIVE_RECOVERY";
            case "REST" -> "REST";
            default -> throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Choose a supported strength-training sector.");
        };

        PhysicalProgressState state = getOrCreateState(userId);
        String tier = req.difficultyTier() == null || req.difficultyTier().isBlank()
                ? (state.getSelectedDifficultyTier() == null ? "BEGINNER" : state.getSelectedDifficultyTier())
                : req.difficultyTier().trim().toUpperCase(Locale.ROOT);
        if (!DIFFICULTY_TIERS.contains(tier)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Choose a supported training difficulty.");
        }

        List<TrainingSession> history = sessionRepository.findByUserIdOrderBySessionDateDesc(userId);
        long completedTrainingSessions = history.stream()
                .filter(session -> "COMPLETED".equals(session.getStatus()))
                .filter(session -> !isRecoveryFocus(session.getFocusType()))
                .count();
        if ("IMPOSSIBLE".equals(tier)) {
            boolean hasLimitations = state.getLimitations() != null
                    && !state.getLimitations().isBlank()
                    && !state.getLimitations().equalsIgnoreCase("None")
                    && !state.getLimitations().equalsIgnoreCase("None reported");
            if (!"ADVANCED".equalsIgnoreCase(state.getTrainingStage())
                    || completedTrainingSessions < 12 || hasLimitations) {
                throw new BusinessException(HttpStatus.BAD_REQUEST,
                        "Impossible Challenge unlocks after Advanced readiness, 12 completed training sessions, and no active limitations.");
            }
            if (!"REST".equals(sector)) {
                PlayerResourceStatus resources = resourceRepository.findByUserId(userId).orElse(null);
                if (resources != null && ((resources.getPhysicalFatigue() != null && resources.getPhysicalFatigue() >= 75)
                        || (resources.getRecoveryFeeling() != null && resources.getRecoveryFeeling() <= 30))) {
                    throw new BusinessException(HttpStatus.CONFLICT,
                            "Recovery indicators are low. Choose a lower difficulty or Rest today.");
                }
            }
        }

        LocalDate todayDate = LocalDate.now(TRAINING_ZONE);
        TrainingSession existing = getOrGenerateTodaySession(userId, state, todayDate);
        if (!"NOT_STARTED".equals(existing.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "Today's workout can only be changed before warm-up or exercise logging starts.");
        }

        PlayerResourceStatus resources = resourceRepository.findByUserId(userId).orElse(null);
        boolean recoveryRecommended = resources != null
                && ((resources.getPhysicalFatigue() != null && resources.getPhysicalFatigue() >= 75)
                || (resources.getRecoveryFeeling() != null && resources.getRecoveryFeeling() <= 30));
        if (recoveryRecommended && !isRecoveryFocus(focus)) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "Your recovery check-in recommends a rest day. Choose Rest or update your recovery check-in first.");
        }

        state.setSelectedDifficultyTier(tier);
        TrainingSession selected = buildSessionForFocus(userId, state, todayDate,
                todayDate.getDayOfWeek().name(), focus, null);
        selected.setId(existing.getId());
        selected.setCreatedAt(existing.getCreatedAt());
        selected.setSelectedSector(sector);
        state.setSelectedStrengthSector(sector);
        state.setUpdatedAt(Instant.now());
        Query replaceQuery = new Query(Criteria.where("_id").is(existing.getId())
                .and("userId").is(userId).and("status").is("NOT_STARTED"));
        TrainingSession saved = mongoTemplate.findAndReplace(
                replaceQuery, selected, FindAndReplaceOptions.options().returnNew());
        if (saved == null) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "Today's workout started while you were changing it. Refresh and try again.");
        }
        stateRepository.save(state);
        return saved;
    }

    public Map<String, Object> saveWeeklyRotation(String userId, Map<String, Object> req) {
        Object rawRotation = req.get("rotation");
        if (!(rawRotation instanceof Map<?, ?> rotation)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "A seven-day workout rotation is required.");
        }

        PhysicalProgressState state = getOrCreateState(userId);
        Map<String, String> sectors = new LinkedHashMap<>();
        Map<String, String> startTimes = new LinkedHashMap<>();
        for (String day : WEEKDAYS) {
            Object rawDay = rotation.get(day);
            if (!(rawDay instanceof Map<?, ?> dayPlan)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "A workout selection is required for " + day + ".");
            }
            String sector = String.valueOf(dayPlan.get("sector")).trim().toUpperCase(Locale.ROOT);
            if (!SECTORS.contains(sector)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "Choose a supported training sector for " + day + ".");
            }
            String startTime = dayPlan.get("startTime") == null ? "" : dayPlan.get("startTime").toString().trim();
            if (!startTime.isEmpty() && !"REST".equals(sector)) {
                try {
                    LocalTime.parse(startTime, SCHEDULE_TIME_FORMAT);
                } catch (RuntimeException ex) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "Use a 24-hour HH:mm workout time for " + day + ".");
                }
                int duration = Math.min(60, Math.max(10, state.getAvailableMinutesPerDay()));
                LocalTime endTime = LocalTime.parse(startTime, SCHEDULE_TIME_FORMAT).plusMinutes(duration);
                if (!endTime.isAfter(LocalTime.parse(startTime, SCHEDULE_TIME_FORMAT))
                        || endTime.equals(LocalTime.MIDNIGHT)) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "A workout cannot cross midnight.");
                }
                validateWorkoutSlot(userId, day, startTime, endTime.format(SCHEDULE_TIME_FORMAT));
                startTimes.put(day, startTime);
            }
            sectors.put(day, sector);
        }
        long activeDays = sectors.values().stream()
                .filter(sector -> !"REST".equals(sector) && !"RECOVERY".equals(sector))
                .count();
        if (activeDays > state.getAvailableDaysPerWeek()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Your rotation exceeds your selected " + state.getAvailableDaysPerWeek()
                            + " available training days. Update your availability or add recovery days.");
        }
        for (int dayIndex = 0; dayIndex < WEEKDAYS.size(); dayIndex++) {
            String todaySector = sectors.get(WEEKDAYS.get(dayIndex));
            String nextSector = sectors.get(WEEKDAYS.get((dayIndex + 1) % WEEKDAYS.size()));
            boolean consecutiveTraining = !List.of("REST", "RECOVERY").contains(todaySector)
                    && !List.of("REST", "RECOVERY").contains(nextSector);
            if (consecutiveTraining && (todaySector.equals(nextSector)
                    || "FULL_BODY".equals(todaySector) || "FULL_BODY".equals(nextSector))) {
                throw new BusinessException(HttpStatus.BAD_REQUEST,
                        "Add a rest or active-recovery day between consecutive " + todaySector
                                + " and " + nextSector + " sessions.");
            }
        }

        state.setWeeklyWorkoutSectors(sectors);
        state.setWeeklyWorkoutStartTimes(startTimes);
        state.setUpdatedAt(Instant.now());
        PhysicalProgressState saved = stateRepository.save(state);

        LocalDate today = LocalDate.now(TRAINING_ZONE);
        sessionRepository.findByUserIdAndSessionDate(userId, today).ifPresent(existing -> {
            if ("NOT_STARTED".equals(existing.getStatus())) {
                sessionRepository.delete(existing);
            }
        });
        TrainingSession todaySession = getOrGenerateTodaySession(userId, saved, today);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("progressState", saved);
        result.put("todaySession", todaySession);
        result.put("weeklyCalendar", getDashboardCalendar(saved, today));
        return result;
    }

    public TrainingSession getOrGenerateTodaySession(String userId, PhysicalProgressState state, LocalDate date) {
        TrainingSession existing = sessionRepository.findByUserIdAndSessionDate(userId, date).orElse(null);
        if (existing != null) {
            if (!"COMPLETED".equals(existing.getStatus()) && isRecoveryFocus(existing.getFocusType())
                    && existing.getXpReward() != 0L) {
                existing.setXpReward(0L);
                return sessionRepository.save(existing);
            }
            return existing;
        }
        DayOfWeek dow = date.getDayOfWeek();
        String defaultFocus = switch (dow) {
            case MONDAY -> "PUSH";
            case TUESDAY -> "LOWER_BODY";
            case WEDNESDAY -> "PULL_BACK";
            case THURSDAY -> "ACTIVE_RECOVERY";
            case FRIDAY -> "FULL_BODY";
            case SATURDAY -> "REST";
            case SUNDAY -> "REST";
        };
        String configuredSector = state.getWeeklyWorkoutSectors() == null
                ? null : state.getWeeklyWorkoutSectors().get(dow.name());
        String focusType = configuredSector == null
                ? defaultFocus : focusForSector(scheduledSector(state, dow.name(), defaultFocus));

        PlayerResourceStatus res = resourceRepository.findByUserId(userId).orElse(null);
        String recoveryNote = null;
        if (res != null && ((res.getPhysicalFatigue() != null && res.getPhysicalFatigue() >= 75)
                || (res.getRecoveryFeeling() != null && res.getRecoveryFeeling() <= 30))) {
            focusType = "ACTIVE_RECOVERY";
            recoveryNote = "Adapted to Active Recovery today because fatigue is high or recovery check-in is low. Listen to your body.";
        }

        TrainingSession session = buildSessionForFocus(userId, state, date, dow.name(), focusType, recoveryNote);
        try {
            return sessionRepository.save(session);
        } catch (DuplicateKeyException ignored) {
            return sessionRepository.findByUserIdAndSessionDate(userId, date).orElse(session);
        }
    }

    public TrainingSession completeWarmup(String userId, String sessionId) {
        TrainingSession session = sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Training session not found"));
        if ("COMPLETED".equals(session.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Completed workouts cannot be changed.");
        }
        if ("PAUSED".equals(session.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Resume the workout before logging warm-up.");
        }
        if (session.isWarmupCompleted()) {
            return session;
        }
        Query q = new Query(Criteria.where("_id").is(sessionId).and("userId").is(userId)
                .and("warmupCompleted").ne(true).and("status").nin("COMPLETED", "PAUSED"));
        Update u = new Update().set("warmupCompleted", true).set("status", "IN_PROGRESS");
        TrainingSession updated = mongoTemplate.findAndModify(q, u, FindAndModifyOptions.options().returnNew(true), TrainingSession.class);
        if (updated == null) return session;

        return sessionRepository.save(updated);
    }

    public TrainingSession pauseSession(String userId, String sessionId) {
        TrainingSession session = sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Training session not found"));
        if (!"IN_PROGRESS".equals(session.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Only an in-progress workout can be paused.");
        }
        Query q = new Query(Criteria.where("_id").is(sessionId).and("userId").is(userId).and("status").is("IN_PROGRESS"));
        TrainingSession updated = mongoTemplate.findAndModify(q, new Update().set("status", "PAUSED"),
                FindAndModifyOptions.options().returnNew(true), TrainingSession.class);
        if (updated == null) {
            throw new BusinessException(HttpStatus.CONFLICT, "Workout status changed. Refresh and try again.");
        }
        return updated;
    }

    public TrainingSession resumeSession(String userId, String sessionId) {
        TrainingSession session = sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Training session not found"));
        if (!"PAUSED".equals(session.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Only a paused workout can be resumed.");
        }
        Query q = new Query(Criteria.where("_id").is(sessionId).and("userId").is(userId).and("status").is("PAUSED"));
        TrainingSession updated = mongoTemplate.findAndModify(q, new Update().set("status", "IN_PROGRESS"),
                FindAndModifyOptions.options().returnNew(true), TrainingSession.class);
        if (updated == null) {
            throw new BusinessException(HttpStatus.CONFLICT, "Workout status changed. Refresh and try again.");
        }
        return updated;
    }

    public Map<String, Object> logExerciseSet(String userId, String sessionId, String exerciseCode,
                                               int actualValue, String resistance) {
        if (actualValue <= 0 || actualValue > 3600) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Recorded reps/duration must be between 1 and 3600.");
        }
        TrainingSession session = sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Training session not found"));
        if ("PAUSED".equals(session.getStatus()) || "COMPLETED".equals(session.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Resume the workout before recording another set.");
        }
        TrainingSession.SessionExercise target = session.getExercises().stream()
                .filter(e -> exerciseCode.equals(e.getExerciseCode()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Exercise not found in session"));
        if (target.isSkipped()) {
            throw new BusinessException(HttpStatus.CONFLICT, "Skipped exercises cannot accept set records.");
        }
        if (target.getCompletedSets().size() >= target.getSets()) {
            throw new BusinessException(HttpStatus.CONFLICT, "All prescribed sets for this exercise are already logged.");
        }
        int maxActualValue = switch (target.getUnit()) {
            case "seconds" -> Math.min(3600, target.getTargetMinReps() + 30);
            case "minutes" -> Math.min(3600, target.getTargetMinReps() + 15);
            default -> Math.min(3600, target.getTargetMinReps() + 10);
        };
        if (actualValue > maxActualValue) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Recorded value is outside the safe range for this exercise target.");
        }

        TrainingSession.LoggedSet set = new TrainingSession.LoggedSet();
        set.setSetNumber(target.getCompletedSets().size() + 1);
        set.setValue(actualValue);
        set.setUnit(target.getUnit());
        if (resistance != null && !resistance.isBlank()) {
            if (resistance.length() > 80) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "Resistance notes must be 80 characters or fewer.");
            }
            set.setResistance(resistance.trim());
        }
        set.setRecordedAt(Instant.now());
        target.getCompletedSets().add(set);
        if ("NOT_STARTED".equals(session.getStatus())) {
            session.setStatus("IN_PROGRESS");
        }

        long xpDelta = 0L;
        if (target.getCompletedSets().size() >= target.getSets()) {
            target.setCompleted(true);
        }

        // Verified Personal Record check (only strictly greater than previous verified PR!)
        boolean newPr = false;
        PersonalRecord existingPr = isRecoveryFocus(session.getFocusType()) ? null
                : prRepository.findByUserIdAndExerciseKey(userId, target.getExerciseCode()).orElse(null);
        if (!isRecoveryFocus(session.getFocusType()) && (existingPr == null || actualValue > existingPr.getBestValue())) {
            boolean beatenExisting = existingPr != null;
            PersonalRecord pr = existingPr != null ? existingPr : new PersonalRecord();
            pr.setUserId(userId);
            pr.setExerciseKey(target.getExerciseCode());
            pr.setExerciseName(target.getName());
            pr.setUnit(target.getUnit());
            if (beatenExisting) pr.setPreviousValue(existingPr.getBestValue());
            pr.setBestValue(actualValue);
            pr.setAchievedAt(Instant.now());
            prRepository.save(pr);

            if (beatenExisting) {
                newPr = true;
                target.setPersonalRecordAchieved(true);
            }
        }

        session.setTotalXpEarned(session.getTotalXpEarned() + xpDelta);
        TrainingSession saved = sessionRepository.save(session);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("session", saved);
        out.put("xpAwarded", xpDelta);
        out.put("newPersonalRecord", newPr);
        out.put("stats", playerProfileService.getStats(userId));
        return out;
    }

    public TrainingSession skipExercise(String userId, String sessionId, String exerciseCode) {
        TrainingSession session = sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Training session not found"));
        if ("PAUSED".equals(session.getStatus()) || "COMPLETED".equals(session.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Resume the workout before changing exercise status.");
        }
        TrainingSession.SessionExercise target = session.getExercises().stream()
                .filter(e -> exerciseCode.equals(e.getExerciseCode()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Exercise not found in session"));
        if (target.isCompleted()) {
            throw new BusinessException(HttpStatus.CONFLICT, "Completed exercises cannot be skipped.");
        }
        target.setSkipped(true);
        session.setStatus("IN_PROGRESS");
        return sessionRepository.save(session);
    }

    public Map<String, Object> completeSession(String userId, String sessionId, Integer rpe, String notes) {
        TrainingSession existing = sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Training session not found"));
        if ("REST".equals(existing.getFocusType())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Rest days do not need completion and never award XP.");
        }
        if ("PAUSED".equals(existing.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Resume the workout before completing it.");
        }
        if ("COMPLETED".equals(existing.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Workout session already completed; duplicate XP blocked.");
        }
        if (!isRecoveryFocus(existing.getFocusType()) && !existing.isWarmupCompleted()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Complete the warm-up before finishing this workout.");
        }
        int totalLoggedSets = existing.getExercises().stream().mapToInt(e -> e.getCompletedSets().size()).sum();
        boolean hasCompletedExercise = existing.getExercises().stream().anyMatch(TrainingSession.SessionExercise::isCompleted);
        boolean allExercisesResolved = !existing.getExercises().isEmpty()
                && existing.getExercises().stream().allMatch(e -> e.isCompleted() || e.isSkipped());
        if (totalLoggedSets == 0 || !hasCompletedExercise || !allExercisesResolved) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Complete all prescribed sets or explicitly skip remaining exercises before finishing the workout.");
        }
        boolean validFullWorkout = existing.isWarmupCompleted()
                && existing.getExercises().stream().allMatch(e -> e.isCompleted() && !e.isSkipped());

        Query q = new Query(Criteria.where("_id").is(sessionId).and("userId").is(userId).and("status").ne("COMPLETED"));
        Update u = new Update()
                .set("status", "COMPLETED")
                .set("completedAt", Instant.now())
                .set("perceivedEffort", rpe != null ? Math.max(1, Math.min(10, rpe)) : 6)
                .set("notes", notes != null ? notes.trim() : "Completed home training session");
        TrainingSession updated = mongoTemplate.findAndModify(q, u, FindAndModifyOptions.options().returnNew(true), TrainingSession.class);
        if (updated == null) {
            throw new BusinessException(HttpStatus.CONFLICT, "Workout session already completed; duplicate XP blocked.");
        }

        long targetSessionXp = 0L;
        if (!isRecoveryFocus(updated.getFocusType()) && validFullWorkout) {
            targetSessionXp = updated.getXpReward() + (updated.isWarmupCompleted() ? WARMUP_XP : 0L);
            for (TrainingSession.SessionExercise exercise : updated.getExercises()) {
                if (exercise.isCompleted() && !exercise.isExerciseXpAwarded()) {
                    targetSessionXp += COMPLETED_EXERCISE_XP;
                    exercise.setExerciseXpAwarded(true);
                }
                if (exercise.isCompleted() && exercise.isPersonalRecordAchieved()
                        && !exercise.isPersonalRecordXpAwarded()) {
                    targetSessionXp += VERIFIED_PR_XP;
                    exercise.setPersonalRecordXpAwarded(true);
                }
            }
        }
        long sessionBonus = Math.max(0L, targetSessionXp - updated.getTotalXpEarned());
        if (sessionBonus > 0) {
            XpTransaction tx = xpLedgerService.awardVerifiedXp(
                    userId, null, sessionId, Enums.ActivityCategory.FITNESS, sessionBonus,
                    "Completed " + updated.getSessionTitle() + " (" + totalLoggedSets + " sets logged)",
                    "WK:" + sessionId,
                    "Workout Completed: " + updated.getSessionTitle()
            );
            updated.setRewardTransactionUid(tx.getTransactionUid());
            updated.setTotalXpEarned(updated.getTotalXpEarned() + sessionBonus);
        }
        sessionRepository.save(updated);

        // Update muscle-group history, streak, and conservative progressive overload
        PhysicalProgressState state = getOrCreateState(userId);
        LocalDate today = updated.getSessionDate() != null ? updated.getSessionDate() : LocalDate.now(TRAINING_ZONE);
        if (!isRecoveryFocus(updated.getFocusType())) {
            for (String mg : updated.getMuscleGroups()) {
                state.getMuscleLastTrained().put(mg, today);
            }
            if (state.getLastCompletedDate() == null) {
                state.setTrainingStreakDays(1);
            } else if (state.getLastCompletedDate().equals(today.minusDays(1))) {
                state.setTrainingStreakDays(state.getTrainingStreakDays() + 1);
            } else if (!state.getLastCompletedDate().equals(today)) {
                state.setTrainingStreakDays(1);
            }
            state.setLastCompletedDate(today);
        }

        // Controlled Progressive Overload: advance at most 1 stage only if controlled form (RPE <= 8) and target sets hit
        List<String> advancements = new ArrayList<>();
        boolean controlledRpe = rpe == null || rpe <= 8;
        if (controlledRpe && !isRecoveryFocus(updated.getFocusType())) {
            for (TrainingSession.SessionExercise ex : updated.getExercises()) {
                boolean metAllSets = ex.getCompletedSets().size() >= ex.getSets()
                        && ex.getCompletedSets().stream().allMatch(ls -> ls.getValue() >= ex.getTargetMinReps());
                if (metAllSets) {
                    if ("PUSH".equals(ex.getLadderType()) && state.getPushStage() < PUSH_LADDER.size() && ex.getProgressionStage() == state.getPushStage()) {
                        state.setPushStage(state.getPushStage() + 1);
                        String msg = "Push progression unlocked Stage " + state.getPushStage() + ": " + PUSH_LADDER.get(state.getPushStage() - 1);
                        advancements.add(msg);
                        state.getProgressionLog().add(0, today + ": " + msg);
                    } else if ("SQUAT".equals(ex.getLadderType()) && state.getSquatStage() < SQUAT_LADDER.size() && ex.getProgressionStage() == state.getSquatStage()) {
                        state.setSquatStage(state.getSquatStage() + 1);
                        String msg = "Squat progression unlocked Stage " + state.getSquatStage() + ": " + SQUAT_LADDER.get(state.getSquatStage() - 1);
                        advancements.add(msg);
                        state.getProgressionLog().add(0, today + ": " + msg);
                    } else if ("PULL".equals(ex.getLadderType()) && state.isHasSafePullupBar() && state.getPullStage() < PULL_LADDER_BAR.size() && ex.getProgressionStage() == state.getPullStage()) {
                        state.setPullStage(state.getPullStage() + 1);
                        String msg = "Pull progression unlocked Stage " + state.getPullStage() + ": " + PULL_LADDER_BAR.get(state.getPullStage() - 1);
                        advancements.add(msg);
                        state.getProgressionLog().add(0, today + ": " + msg);
                    } else if ("CORE".equals(ex.getLadderType()) && state.getCoreStage() < CORE_LADDER.size() && ex.getProgressionStage() == state.getCoreStage()) {
                        state.setCoreStage(state.getCoreStage() + 1);
                        String msg = "Core progression unlocked Stage " + state.getCoreStage() + ": " + CORE_LADDER.get(state.getCoreStage() - 1);
                        advancements.add(msg);
                        state.getProgressionLog().add(0, today + ": " + msg);
                    }
                }
            }
        }
        if (!isRecoveryFocus(updated.getFocusType())) {
            long completedTrainingSessions = sessionRepository.findByUserIdOrderBySessionDateDesc(userId).stream()
                    .filter(session -> "COMPLETED".equals(session.getStatus()))
                    .filter(session -> !isRecoveryFocus(session.getFocusType()))
                    .count();
            boolean noActiveLimitations = state.getLimitations() == null
                    || state.getLimitations().isBlank()
                    || state.getLimitations().equalsIgnoreCase("None")
                    || state.getLimitations().equalsIgnoreCase("None reported");
            if (!"ADVANCED".equalsIgnoreCase(state.getTrainingStage())
                    && completedTrainingSessions >= 12
                    && state.getPushStage() >= 5
                    && state.getSquatStage() >= 4
                    && state.getCoreStage() >= 2
                    && noActiveLimitations) {
                state.setTrainingStage("ADVANCED");
                String msg = "Advanced training level unlocked after verified session and progression milestones.";
                advancements.add(msg);
                state.getProgressionLog().add(0, today + ": " + msg);
            }
        }
        state.setUpdatedAt(Instant.now());
        stateRepository.save(state);

        var unlocked = achievementService.evaluateAndUnlock(userId);
        Map<String, Object> stats = playerProfileService.getStats(userId);
        auditLogService.record(userId, "TRAINING_SESSION_COMPLETED", "training_sessions", sessionId,
                "Completed " + updated.getSessionTitle() + " (+" + sessionBonus + " XP)");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("session", updated);
        result.put("progressState", state);
        result.put("xpAwarded", sessionBonus);
        result.put("advancements", advancements);
        result.put("stats", stats);
        result.put("newlyUnlockedAchievements", unlocked);
        return result;
    }

    public List<TrainingSession> getHistory(String userId) {
        return sessionRepository.findByUserIdOrderBySessionDateDesc(userId);
    }

    private TrainingSession buildSessionForFocus(String userId, PhysicalProgressState state, LocalDate date,
                                                 String dayName, String focus, String recoveryNote) {
        TrainingSession s = new TrainingSession();
        s.setUserId(userId);
        s.setSessionDate(date);
        s.setDayOfWeek(dayName);
        s.setFocusType(focus);
        s.setSelectedSector(sectorForFocus(focus));
        s.setTrainingStage(state.getTrainingStage());
        s.setDifficultyTier(state.getSelectedDifficultyTier() == null ? "BEGINNER" : state.getSelectedDifficultyTier());
        s.setEstimatedMinutes(state.getAvailableMinutesPerDay());
        s.setRecoveryAdjustment(recoveryNote);
        s.setWarmupSteps(List.of(
                "Easy marching in place — 60 seconds",
                "Shoulder & arm circles (forward & backward) — 10 each",
                "Cat-cow spine & hip rotations — 8 slow reps",
                "Ankle circles & gentle bodyweight knee bends — 8 each"
        ));
        s.setCooldownSteps(List.of(
                "Gentle walking to bring breathing down — 2 minutes",
                "Slow nasal breathing (4s inhale / 6s exhale) — 6 rounds",
                "Comfortable chest, hamstring, calf & hip-flexor stretches — 20–30s each (stop if painful)"
        ));

        int sets = "FOUNDATION".equals(state.getTrainingStage()) ? 2
                : "BEGINNER".equals(state.getTrainingStage()) ? 3 : 3;

        switch (focus) {
            case "PUSH" -> {
                s.setSessionTitle("Upper Body Push Strength");
                s.setObjective("Build pushing strength, shoulder stability, and core alignment at home.");
                s.setMuscleGroups(List.of("Chest", "Shoulders", "Triceps", "Core"));
                s.setXpReward(20L);
                s.getExercises().add(pushExercise(state.getPushStage(), sets));
                s.getExercises().add(hasEquipment(state, "DUMBBELLS")
                        ? dumbbellFloorPressExercise(sets) : pikeOrShoulderExercise(state.getTrainingStage(), sets));
                s.getExercises().add(coreExercise(state.getCoreStage(), 2));
            }
            case "LOWER_BODY" -> {
                s.setSessionTitle("Lower Body Strength & Stability");
                s.setObjective("Build quads, hamstrings, glutes, calves, and knee/ankle control.");
                s.setMuscleGroups(List.of("Quadriceps", "Hamstrings", "Glutes", "Calves"));
                s.setXpReward(20L);
                s.getExercises().add(squatExerciseForState(state, sets));
                s.getExercises().add(gluteBridgeExercise(sets));
                s.getExercises().add(calfRaiseExercise(sets));
            }
            case "PULL_BACK" -> {
                s.setSessionTitle("Pull, Back & Posture Control");
                s.setObjective(state.isHasSafePullupBar()
                        ? "Develop safe vertical pulling strength using a load-rated pull-up bar."
                        : hasEquipment(state, "DUMBBELLS") || hasEquipment(state, "RESISTANCE_BAND")
                            ? "Build back and arm strength with the resistance equipment saved in your profile."
                            : "Strengthen upper back, rear delts, and posture using equipment-free floor drills (note: floor drills do not replace exact vertical pull-up resistance).");
                s.setMuscleGroups(List.of("Upper Back", "Mid-Back", "Rear Shoulders", "Biceps / Grip"));
                s.setXpReward(20L);
                s.getExercises().add(pullExerciseForState(state, sets));
                s.getExercises().add(proneYtwExercise(sets));
                s.getExercises().add(reverseSnowAngelExercise(2));
            }
            case "ACTIVE_RECOVERY" -> {
                s.setSessionTitle("Active Recovery & Mobility");
                s.setObjective("Restore circulation, joint mobility, and flexibility without heavy fatigue.");
                s.setMuscleGroups(List.of("Hip Mobility", "Ankle Mobility", "Thoracic Spine"));
                s.setEstimatedMinutes(20);
                s.setXpReward(10L);
                s.getExercises().add(walkExercise("Easy Restorative Walk", 15, "MOBILITY"));
                s.getExercises().add(mobilityOpenBookExercise());
            }
            case "FULL_BODY" -> {
                s.setSessionTitle("Full Body Bodyweight Conditioning");
                s.setObjective("Balanced upper push, lower strength, back posture, and core stability.");
                s.setMuscleGroups(List.of("Chest", "Back", "Quadriceps", "Glutes", "Core"));
                s.setXpReward(20L);
                s.getExercises().add(pushExercise(state.getPushStage(), sets));
                s.getExercises().add(squatExerciseForState(state, sets));
                s.getExercises().add(pullAccessoryForState(state, 2));
                s.getExercises().add(coreExercise(state.getCoreStage(), 2));
            }
            case "CARDIO_CORE" -> {
                s.setSessionTitle("Cardio Endurance, Core & Balance");
                s.setObjective("Improve aerobic stamina, deep core endurance, and single-leg balance.");
                s.setMuscleGroups(List.of("Cardio Endurance", "Core", "Obliques", "Balance"));
                s.setXpReward(15L);
                s.getExercises().add(walkExercise("Brisk Walk or Low-Impact March", 20, "CARDIO"));
                s.getExercises().add(coreExercise(state.getCoreStage(), sets));
                s.getExercises().add(birdDogExercise(2));
            }
            case "CORE" -> {
                s.setSessionTitle("Core Stability & Endurance");
                s.setObjective("Build controlled trunk endurance with stable breathing and pain-free form.");
                s.setMuscleGroups(List.of("Deep Core", "Abdominals", "Obliques", "Lower Back Stability"));
                s.setXpReward(20L);
                s.getExercises().add(coreExercise(state.getCoreStage(), sets));
                s.getExercises().add(birdDogExercise(2));
            }
            case "REST" -> {
                s.setSessionTitle("Rest & Recovery Day");
                s.setObjective("Prioritize rest, sleep, hydration, and recovery. No workout or XP is required.");
                s.setMuscleGroups(List.of("Recovery"));
                s.setEstimatedMinutes(0);
                s.setWarmupSteps(List.of());
                s.setCooldownSteps(List.of("Optional comfortable movement only; stop if uncomfortable."));
                s.setXpReward(0L);
            }
            default -> {
                s.setSessionTitle("Rest & Weekly Recovery Review");
                s.setObjective("Prioritize sleep, hydration, light walking, and next-week readiness.");
                s.setMuscleGroups(List.of("Recovery", "Mobility"));
                s.setEstimatedMinutes(15);
                s.setXpReward(0L);
                s.getExercises().add(walkExercise("Optional Gentle Walk", 10, "MOBILITY"));
            }
        }
        if (isRecoveryFocus(focus)) {
            s.setXpReward(0L);
        }
        applyDifficultyTier(s, s.getDifficultyTier());
        attachPerformanceTargets(userId, s);
        return s;
    }

    private TrainingSession.SessionExercise pushExercise(int stage, int sets) {
        int clamped = Math.max(1, Math.min(PUSH_LADDER.size(), stage));
        String name = PUSH_LADDER.get(clamped - 1);
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        e.setExerciseCode("PUSH_S" + clamped);
        e.setName(name);
        e.setLadderType("PUSH");
        e.setProgressionStage(clamped);
        e.setPrimaryMuscles("Chest (pectoralis major), Front Shoulders, Triceps");
        e.setSupportingMuscles("Deep Core, Serratus Anterior, Glutes");
        e.setStartingPosition(clamped <= 3 ? "Hands securely placed on wall or sturdy elevated surface, body straight." : "Hands slightly wider than shoulder width on floor, core and glutes braced.");
        e.setSteps(List.of(
                "Brace abdomen and keep head, hips, and heels in a straight line.",
                "Lower chest under controlled 2-second tempo with elbows roughly 45° from torso.",
                "Pause briefly at a comfortable, pain-free depth.",
                "Press smoothly back to start without locking out aggressively."
        ));
        e.setBreathing("Inhale while lowering; exhale steadily while pressing up.");
        e.setSets(sets);
        e.setTargetReps(clamped >= 6 ? "6-10 controlled reps" : "8-12 controlled reps");
        e.setTargetMinReps(clamped >= 6 ? 6 : 8);
        e.setUnit("reps");
        e.setRestSeconds(90);
        e.setBeginnerAlt(clamped > 1 ? PUSH_LADDER.get(clamped - 2) : "Shorter range wall push-ups");
        e.setProgressionAlt(clamped < PUSH_LADDER.size() ? PUSH_LADDER.get(clamped) : "3-second eccentric tempo reps");
        e.setCommonMistakes("Sagging hips, flaring elbows wide at 90°, rushing repetitions.");
        e.setSafetyNotes("Stop immediately if you feel sharp wrist, shoulder, or chest pain.");
        e.setEquipmentNote(clamped <= 3 ? "Use a solid wall or non-slip sturdy surface." : "No equipment required.");
        return e;
    }

    private TrainingSession.SessionExercise pikeOrShoulderExercise(String stage, int sets) {
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        boolean advanced = "INTERMEDIATE".equals(stage) || "ADVANCED".equals(stage);
        e.setExerciseCode(advanced ? "PIKE_PUSHUP" : "WALL_SHOULDER_TAP");
        e.setName(advanced ? "Pike Push-Ups (Controlled)" : "Incline Shoulder Taps");
        e.setLadderType("PUSH_ACC");
        e.setProgressionStage(advanced ? 3 : 1);
        e.setPrimaryMuscles("Front & Side Shoulders, Triceps");
        e.setSupportingMuscles("Upper Chest, Core Stability");
        e.setStartingPosition(advanced ? "Hips raised in inverted-V on floor, hands shoulder-width." : "Steady incline plank with feet wider than shoulders.");
        e.setSteps(List.of("Keep neck neutral and shoulders packed down.", "Perform each repetition slowly with zero torso twisting.", "Return smoothly to starting position."));
        e.setBreathing("Steady controlled exhale on exertion.");
        e.setSets(sets);
        e.setTargetReps(advanced ? "6-8 reps" : "10 alternating taps");
        e.setTargetMinReps(advanced ? 6 : 8);
        e.setUnit("reps");
        e.setRestSeconds(75);
        e.setBeginnerAlt("Standing arm raises / shorter hold");
        e.setProgressionAlt("Elevated pike push-ups");
        e.setCommonMistakes("Holding breath, shrugging shoulders toward ears, swinging hips.");
        e.setSafetyNotes("Avoid overhead load if you experience dizziness or shoulder pinching.");
        e.setEquipmentNote("No equipment required.");
        return e;
    }

    private TrainingSession.SessionExercise dumbbellFloorPressExercise(int sets) {
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        e.setExerciseCode("DUMBBELL_FLOOR_PRESS");
        e.setName("Dumbbell Floor Press");
        e.setLadderType("PUSH_ACC");
        e.setProgressionStage(1);
        e.setPrimaryMuscles("Chest, Front Shoulders, Triceps");
        e.setSupportingMuscles("Core, Forearms");
        e.setStartingPosition("Lie on a clear floor with knees bent and one dumbbell securely held in each hand.");
        e.setSteps(List.of(
                "Keep wrists straight and elbows angled comfortably below shoulder level.",
                "Press both dumbbells above the chest without banging them together.",
                "Lower slowly until upper arms lightly touch the floor."
        ));
        e.setBreathing("Exhale during the press; inhale during the controlled lowering.");
        e.setSets(sets);
        e.setTargetReps("8-12 controlled reps");
        e.setTargetMinReps(8);
        e.setUnit("reps");
        e.setRestSeconds(90);
        e.setBeginnerAlt("Use a lighter pair or perform wall push-ups.");
        e.setProgressionAlt("Increase resistance gradually while maintaining the same controlled range.");
        e.setCommonMistakes("Bouncing elbows, bent wrists, or using a load that prevents smooth control.");
        e.setSafetyNotes("Use a clear floor and a manageable load; stop if shoulder or wrist pain occurs.");
        e.setEquipmentNote("Use only a matched, secure dumbbell pair selected in your equipment profile.");
        e.setTempo("2 seconds lowering · brief pause · 2 seconds pressing");
        e.setResistance("Record the dumbbell weight used for each set.");
        return e;
    }

    private TrainingSession.SessionExercise dumbbellRowExercise(int sets) {
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        e.setExerciseCode("DUMBBELL_ROW");
        e.setName("Supported Single-Arm Dumbbell Row");
        e.setLadderType("BACK_ACC");
        e.setProgressionStage(1);
        e.setPrimaryMuscles("Lats, Mid-Back, Rear Shoulders");
        e.setSupportingMuscles("Biceps, Forearms, Core");
        e.setStartingPosition("Brace one hand on a stable, non-slip surface and hinge at the hips with a neutral back.");
        e.setSteps(List.of(
                "Keep the dumbbell close to your body and shoulder relaxed.",
                "Pull the elbow toward the hip without rotating the trunk.",
                "Lower the weight slowly and repeat both sides."
        ));
        e.setBreathing("Exhale while rowing; inhale while lowering.");
        e.setSets(sets);
        e.setTargetReps("8-12 controlled reps per side");
        e.setTargetMinReps(8);
        e.setUnit("reps");
        e.setRestSeconds(75);
        e.setBeginnerAlt("Use a lighter dumbbell or perform prone Y-T-W raises.");
        e.setProgressionAlt("Increase resistance slightly only after all target reps stay controlled.");
        e.setCommonMistakes("Twisting the torso, rounding the back, or jerking the weight.");
        e.setSafetyNotes("Use a stable support and a manageable load; stop on back or shoulder pain.");
        e.setEquipmentNote("Use one securely gripped dumbbell and a stable support.");
        e.setTempo("2 seconds pulling · brief squeeze · 3 seconds lowering");
        e.setResistance("Record dumbbell weight used for each set.");
        return e;
    }

    private TrainingSession.SessionExercise resistanceBandRowExercise(int sets) {
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        e.setExerciseCode("RESISTANCE_BAND_ROW");
        e.setName("Seated Resistance-Band Row");
        e.setLadderType("PULL");
        e.setProgressionStage(1);
        e.setPrimaryMuscles("Mid-Back, Lats, Rear Shoulders");
        e.setSupportingMuscles("Biceps, Forearms, Core");
        e.setStartingPosition("Sit with legs extended comfortably and place a sound, manufacturer-rated band around both feet.");
        e.setSteps(List.of(
                "Keep the band away from your face and check it for wear before each session.",
                "Sit tall, draw elbows toward your sides, and squeeze shoulder blades gently.",
                "Return slowly without rounding your back or letting the band snap forward."
        ));
        e.setBreathing("Exhale as you row; inhale during the slow return.");
        e.setSets(sets);
        e.setTargetReps("10-15 controlled reps");
        e.setTargetMinReps(10);
        e.setUnit("reps");
        e.setRestSeconds(75);
        e.setBeginnerAlt("Use a lighter band or shorten the range.");
        e.setProgressionAlt("Use a slightly stronger rated band only after clean target sets.");
        e.setCommonMistakes("Leaning backward, shrugging, or allowing the band to recoil.");
        e.setSafetyNotes("Do not use a damaged band or attach it to an unverified anchor.");
        e.setEquipmentNote("A sound resistance band, looped around the feet without an anchor.");
        e.setTempo("2 seconds pulling · 1 second squeeze · 3 seconds return");
        e.setResistance("Record band color or manufacturer resistance level.");
        return e;
    }

    private TrainingSession.SessionExercise pullExerciseForState(PhysicalProgressState state, int sets) {
        if (state.isHasSafePullupBar()) {
            return pullExercise(state.getPullStage(), sets, true);
        }
        if (hasEquipment(state, "DUMBBELLS")) return dumbbellRowExercise(sets);
        if (hasEquipment(state, "RESISTANCE_BAND")) return resistanceBandRowExercise(sets);
        return pullExercise(state.getPullStage(), sets, false);
    }

    private TrainingSession.SessionExercise pullAccessoryForState(PhysicalProgressState state, int sets) {
        if (hasEquipment(state, "DUMBBELLS")) return dumbbellRowExercise(sets);
        if (hasEquipment(state, "RESISTANCE_BAND")) return resistanceBandRowExercise(sets);
        return proneYtwExercise(sets);
    }

    private TrainingSession.SessionExercise squatExerciseForState(PhysicalProgressState state, int sets) {
        if (hasEquipment(state, "DUMBBELLS")) {
            return dumbbellGobletSquatExercise(state.getSquatStage(), sets);
        }
        return squatExercise(state.getSquatStage(), sets, state.isHasStableChair());
    }

    private TrainingSession.SessionExercise dumbbellGobletSquatExercise(int stage, int sets) {
        int target = Math.min(12, 8 + Math.max(0, stage - 1));
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        e.setExerciseCode("DUMBBELL_GOBLET_SQUAT_S" + stage);
        e.setName("Dumbbell Goblet Squat");
        e.setLadderType("SQUAT");
        e.setProgressionStage(stage);
        e.setPrimaryMuscles("Quadriceps, Glutes");
        e.setSupportingMuscles("Hamstrings, Core, Upper Back");
        e.setStartingPosition("Stand with feet comfortable and hold one light dumbbell close to the chest.");
        e.setSteps(List.of(
                "Brace gently and sit hips down between the feet while keeping heels grounded.",
                "Keep knees tracking in line with toes and chest comfortably upright.",
                "Stand smoothly without bouncing or locking the knees."
        ));
        e.setBreathing("Inhale while lowering; exhale while standing.");
        e.setSets(sets);
        e.setTargetReps(target + "-" + Math.min(15, target + 4) + " controlled reps");
        e.setTargetMinReps(target);
        e.setUnit("reps");
        e.setRestSeconds(90);
        e.setBeginnerAlt("Use bodyweight squats or sit-to-stands.");
        e.setProgressionAlt("Increase repetitions gradually, then add only a small, manageable load.");
        e.setCommonMistakes("Heels lifting, knees collapsing inward, or using a load that changes posture.");
        e.setSafetyNotes("Use a light load and pain-free range; stop if knee, hip, or back pain occurs.");
        e.setEquipmentNote("Use one securely held dumbbell; a chair may be placed behind you as a depth guide.");
        e.setTempo("3 seconds lowering · brief pause · 2 seconds standing");
        e.setResistance("Record dumbbell weight used for each set.");
        return e;
    }

    private TrainingSession.SessionExercise squatExercise(int stage, int sets, boolean hasChair) {
        int clamped = Math.max(1, Math.min(SQUAT_LADDER.size(), stage));
        String name = SQUAT_LADDER.get(clamped - 1);
        if (clamped == 6 && !hasChair) name = "Split Squats (Slow Tempo)";
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        e.setExerciseCode("SQUAT_S" + clamped);
        e.setName(name);
        e.setLadderType("SQUAT");
        e.setProgressionStage(clamped);
        e.setPrimaryMuscles("Quadriceps, Glutes");
        e.setSupportingMuscles("Hamstrings, Calves, Adductors, Core");
        e.setStartingPosition("Feet grounded evenly, torso upright, gaze forward.");
        e.setSteps(List.of(
                "Sit hips back and down under control while keeping heels planted.",
                "Track knees gently in line with toes.",
                "Drive smoothly back up through full foot to standing."
        ));
        e.setBreathing("Inhale on the way down; exhale as you stand up.");
        e.setSets(sets);
        e.setTargetReps(clamped >= 4 ? "8-12 reps per leg" : "10-15 controlled reps");
        e.setTargetMinReps(clamped >= 4 ? 8 : 10);
        e.setUnit("reps");
        e.setRestSeconds(75);
        e.setBeginnerAlt(clamped > 1 ? SQUAT_LADDER.get(clamped - 2) : "Sit-to-stand from sturdy chair");
        e.setProgressionAlt(clamped < SQUAT_LADDER.size() ? SQUAT_LADDER.get(clamped) : "Paused single-leg squat");
        e.setCommonMistakes("Heels lifting, knees collapsing inward, rounding lower back.");
        e.setSafetyNotes("Use only a sturdy non-slip chair if assisting; stop on sharp knee pain.");
        e.setEquipmentNote("No equipment required (optional sturdy chair for balance/split squat).");
        return e;
    }

    private TrainingSession.SessionExercise gluteBridgeExercise(int sets) {
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        e.setExerciseCode("GLUTE_BRIDGE");
        e.setName("Glute Bridge");
        e.setLadderType("LOWER_ACC");
        e.setProgressionStage(1);
        e.setPrimaryMuscles("Glutes, Hamstrings");
        e.setSupportingMuscles("Lower Back Stability, Core");
        e.setStartingPosition("Lie on back, knees bent, feet flat hip-width apart.");
        e.setSteps(List.of("Brace core gently.", "Press through heels to lift hips until knees-hips-shoulders align.", "Hold 1 second squeezing glutes, then lower slowly."));
        e.setBreathing("Exhale while lifting hips; inhale lowering.");
        e.setSets(sets);
        e.setTargetReps("12-15 reps");
        e.setTargetMinReps(10);
        e.setUnit("reps");
        e.setRestSeconds(60);
        e.setBeginnerAlt("Smaller comfortable hip lift");
        e.setProgressionAlt("Single-leg glute bridge");
        e.setCommonMistakes("Overarching lower back at top instead of squeezing glutes.");
        e.setSafetyNotes("Stop on hamstring cramping or back discomfort.");
        e.setEquipmentNote("Floor or optional mat.");
        return e;
    }

    private TrainingSession.SessionExercise calfRaiseExercise(int sets) {
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        e.setExerciseCode("CALF_RAISE");
        e.setName("Standing Calf Raises");
        e.setLadderType("LOWER_ACC");
        e.setProgressionStage(1);
        e.setPrimaryMuscles("Calves (Gastrocnemius & Soleus)");
        e.setSupportingMuscles("Ankle Stabilizers, Foot Arch");
        e.setStartingPosition("Stand tall near a wall for light balance.");
        e.setSteps(List.of("Rise steadily onto balls of both feet.", "Pause 1 second at top.", "Lower heels slowly over 2 seconds."));
        e.setBreathing("Breathe normally and rhythmically.");
        e.setSets(sets);
        e.setTargetReps("15-20 reps");
        e.setTargetMinReps(12);
        e.setUnit("reps");
        e.setRestSeconds(45);
        e.setBeginnerAlt("Hold wall for full balance support");
        e.setProgressionAlt("Single-leg calf raises");
        e.setCommonMistakes("Bouncing rapidly at the bottom.");
        e.setSafetyNotes("Use flat non-slip flooring.");
        e.setEquipmentNote("No equipment required.");
        return e;
    }

    private TrainingSession.SessionExercise pullExercise(int stage, int sets, boolean hasSafeBar) {
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        if (hasSafeBar) {
            int clamped = Math.max(1, Math.min(PULL_LADDER_BAR.size(), stage));
            e.setExerciseCode("PULL_BAR_S" + clamped);
            e.setName(PULL_LADDER_BAR.get(clamped - 1));
            e.setLadderType("PULL");
            e.setProgressionStage(clamped);
            e.setPrimaryMuscles("Lats, Upper Back, Biceps");
            e.setSupportingMuscles("Forearms, Grip, Rear Shoulders, Core");
            e.setStartingPosition("Grip your properly installed, load-rated pull-up bar with shoulders gently engaged.");
            e.setSteps(List.of("Depress shoulder blades down and back.", "Perform controlled vertical pull/negative without swinging.", "Lower under full control."));
            e.setBreathing("Exhale pulling up; inhale lowering.");
            e.setSets(sets);
            e.setTargetReps(clamped <= 2 ? "5-8 controlled reps" : "4-8 controlled reps");
            e.setTargetMinReps(4);
            e.setUnit("reps");
            e.setRestSeconds(120);
            e.setBeginnerAlt(clamped > 1 ? PULL_LADDER_BAR.get(clamped - 2) : "Dead hang / scapular shrugs");
            e.setProgressionAlt(clamped < PULL_LADDER_BAR.size() ? PULL_LADDER_BAR.get(clamped) : "Slow-tempo weighted/L-sit progression");
            e.setCommonMistakes("Swinging legs, shrugging shoulders, hanging from unsafe structures.");
            e.setSafetyNotes("CRITICAL: Use ONLY a properly installed, load-rated pull-up bar. Never hang from pipes, unsupported slabs, weak doorframes, or unverified rods.");
            e.setEquipmentNote("Verified load-rated pull-up bar required.");
        } else {
            e.setExerciseCode("SUPERMAN_PULL");
            e.setName("Superman Floor Pulls (Equipment-Free Alternative)");
            e.setLadderType("PULL_ALT");
            e.setProgressionStage(1);
            e.setPrimaryMuscles("Upper Back, Mid-Back, Rear Shoulders, Spinal Erectors");
            e.setSupportingMuscles("Glutes, Neck Stabilizers");
            e.setStartingPosition("Lie face down on floor/mat with arms extended overhead.");
            e.setSteps(List.of("Lift chest slightly off the floor while keeping gaze down.", "Draw elbows back toward ribs squeezing shoulder blades together.", "Hold 2 seconds, return arms smoothly forward."));
            e.setBreathing("Exhale as elbows pull back; inhale extending forward.");
            e.setSets(sets);
            e.setTargetReps("10-12 controlled reps");
            e.setTargetMinReps(8);
            e.setUnit("reps");
            e.setRestSeconds(60);
            e.setBeginnerAlt("Keep feet resting firmly on floor");
            e.setProgressionAlt("3-second isometric squeeze per rep");
            e.setCommonMistakes("Cranking neck upward or over-arching lower back.");
            e.setSafetyNotes("NOTE: Floor pulling exercises strengthen posture & back endurance but do NOT provide the exact vertical resistance of pull-ups.");
            e.setEquipmentNote("No pull-up bar required.");
        }
        return e;
    }

    private TrainingSession.SessionExercise proneYtwExercise(int sets) {
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        e.setExerciseCode("PRONE_YTW");
        e.setName("Prone Y-T-W Raises");
        e.setLadderType("BACK_ALT");
        e.setProgressionStage(1);
        e.setPrimaryMuscles("Upper Back, Lower Traps, Rear Delts");
        e.setSupportingMuscles("Rotator Cuff, Posture Stabilizers");
        e.setStartingPosition("Lie face down, forehead hovering gently above mat.");
        e.setSteps(List.of("Raise arms softly into a Y shape (thumbs up) for 2 seconds.", "Move into a T shape squeezing between shoulder blades.", "Pull elbows in to a W shape, then rest gently."));
        e.setBreathing("Smooth continuous breathing; avoid holding breath.");
        e.setSets(sets);
        e.setTargetReps("6 full Y-T-W cycles");
        e.setTargetMinReps(5);
        e.setUnit("reps");
        e.setRestSeconds(60);
        e.setBeginnerAlt("Perform standing leaning slightly forward");
        e.setProgressionAlt("Add 3-second isometric hold in each position");
        e.setCommonMistakes("Rushing or shrugging shoulders up.");
        e.setSafetyNotes("Stay within pain-free shoulder range.");
        e.setEquipmentNote("No equipment required.");
        return e;
    }

    private TrainingSession.SessionExercise reverseSnowAngelExercise(int sets) {
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        e.setExerciseCode("REV_SNOW_ANGEL");
        e.setName("Reverse Snow Angels");
        e.setLadderType("BACK_ALT");
        e.setProgressionStage(1);
        e.setPrimaryMuscles("Mid-Back, Rear Delts, Trapezius");
        e.setSupportingMuscles("Spinal Erectors");
        e.setStartingPosition("Lie face down with arms beside hips, palms down.");
        e.setSteps(List.of("Lift hands slightly above floor.", "Sweep arms smoothly overhead in a wide arc keeping elbows soft.", "Sweep back toward hips under slow control."));
        e.setBreathing("Breathe calmly through entire arc.");
        e.setSets(sets);
        e.setTargetReps("8-10 slow arcs");
        e.setTargetMinReps(6);
        e.setUnit("reps");
        e.setRestSeconds(60);
        e.setBeginnerAlt("Keep feet grounded and sweep smaller arc");
        e.setProgressionAlt("4-second slow arc per rep");
        e.setCommonMistakes("Dragging hands on floor or straining neck.");
        e.setSafetyNotes("Equipment-free alternative; does not substitute full pull-up load.");
        e.setEquipmentNote("No equipment required.");
        return e;
    }

    private TrainingSession.SessionExercise coreExercise(int stage, int sets) {
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        int clamped = Math.max(1, Math.min(CORE_LADDER.size(), stage));
        e.setExerciseCode("CORE_S" + clamped);
        e.setName(CORE_LADDER.get(clamped - 1));
        e.setLadderType("CORE");
        e.setProgressionStage(clamped);
        e.setPrimaryMuscles("Deep Core, Abdominals");
        e.setSupportingMuscles("Obliques, Shoulders, Glutes, Lower Back Stability");
        e.setStartingPosition(switch (clamped) {
            case 1 -> "Forearms under shoulders with knees or elevated hands supporting a straight torso.";
            case 2 -> "Forearms under shoulders, toes grounded, body aligned without sagging.";
            case 3 -> "Lie on one side with knees bent, elbow under shoulder, and hips stacked.";
            default -> "Lie on your back with knees bent and arms by your sides; keep lower back comfortable.";
        });
        e.setSteps(switch (clamped) {
            case 1, 2 -> List.of("Tuck ribs gently toward hips.", "Squeeze glutes and push the floor away.", "Hold steadily without sagging or arching the lower back.");
            case 3 -> List.of("Lift hips while keeping shoulders and knees aligned.", "Keep the neck relaxed and breathe smoothly.", "Complete both sides without forcing the hold.");
            default -> List.of("Brace gently and keep the lower back comfortably supported.", "Lift shoulders slightly only if comfortable.", "Breathe normally; stop if the back arches or discomfort begins.");
        });
        e.setBreathing("Short calm nasal breaths throughout hold.");
        e.setSets(sets);
        e.setTargetReps(clamped == 1 ? "20-30 seconds" : clamped == 2 ? "30-45 seconds" : "15-25 seconds");
        e.setTargetMinReps(clamped == 1 ? 20 : clamped == 2 ? 30 : 15);
        e.setUnit("seconds");
        e.setRestSeconds(45);
        e.setBeginnerAlt(clamped > 1 ? CORE_LADDER.get(clamped - 2) : "Incline forearm plank against a wall");
        e.setProgressionAlt(clamped < CORE_LADDER.size() ? CORE_LADDER.get(clamped) : "Controlled longer holds, without maximal effort");
        e.setCommonMistakes("Sagging hips, hiking hips high, holding breath.");
        e.setSafetyNotes("End set early if lower back begins to sag or ache.");
        e.setEquipmentNote("No equipment required (optional mat).");
        return e;
    }

    private TrainingSession.SessionExercise birdDogExercise(int sets) {
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        e.setExerciseCode("BIRD_DOG");
        e.setName("Bird Dog Stability");
        e.setLadderType("CORE");
        e.setProgressionStage(1);
        e.setPrimaryMuscles("Deep Core, Lower Back Stability, Glutes");
        e.setSupportingMuscles("Shoulders, Balance");
        e.setStartingPosition("All fours: hands under shoulders, knees under hips.");
        e.setSteps(List.of("Extend opposite arm and leg straight without rotating hips.", "Pause 2 seconds with braced trunk.", "Return softly and switch sides."));
        e.setBreathing("Exhale while extending; inhale returning.");
        e.setSets(sets);
        e.setTargetReps("8 slow reps per side");
        e.setTargetMinReps(6);
        e.setUnit("reps");
        e.setRestSeconds(45);
        e.setBeginnerAlt("Slide foot or hand along floor separately");
        e.setProgressionAlt("3-second hold + slow knee-to-elbow touch");
        e.setCommonMistakes("Arching lower back or tipping pelvis.");
        e.setSafetyNotes("Pad knees on folded towel if sensitive.");
        e.setEquipmentNote("No equipment required.");
        return e;
    }

    private TrainingSession.SessionExercise walkExercise(String name, int minutes, String ladder) {
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        e.setExerciseCode("WALK_" + ladder);
        e.setName(name);
        e.setLadderType(ladder);
        e.setProgressionStage(1);
        e.setPrimaryMuscles("Cardiorespiratory Endurance, Legs");
        e.setSupportingMuscles("Calves, Hip Flexors, Posture");
        e.setStartingPosition("Comfortable shoes, upright posture, relaxed shoulders.");
        e.setSteps(List.of("Start at easy pace for first 3 minutes.", "Walk steadily while able to speak comfortably.", "Slow pace gradually for final 2 minutes."));
        e.setBreathing("Steady rhythmic nasal/mouth breathing.");
        e.setSets(1);
        e.setTargetReps(minutes + " minutes");
        e.setTargetMinReps(Math.max(5, minutes - 5));
        e.setUnit("minutes");
        e.setRestSeconds(0);
        e.setBeginnerAlt("Split into two shorter 8–10 minute walks");
        e.setProgressionAlt("Include brisk intervals once comfortable");
        e.setCommonMistakes("Over-striding or hunching forward.");
        e.setSafetyNotes("Stop immediately on chest discomfort, dizziness, or unusual breathlessness.");
        e.setEquipmentNote("No equipment required.");
        return e;
    }

    private boolean isRecoveryFocus(String focus) {
        return "REST".equals(focus) || "ACTIVE_RECOVERY".equals(focus);
    }

    private boolean hasEquipment(PhysicalProgressState state, String equipment) {
        return state.getAvailableEquipment() != null && state.getAvailableEquipment().contains(equipment);
    }

    private void attachPerformanceTargets(String userId, TrainingSession session) {
        List<TrainingSession> pastSessions = sessionRepository.findByUserIdOrderBySessionDateDesc(userId);
        for (TrainingSession.SessionExercise exercise : session.getExercises()) {
            if (exercise.getTempo() == null || exercise.getTempo().isBlank()) {
                exercise.setTempo("Use a slow, controlled lowering and smooth return; stop before form breaks.");
            }
            if (exercise.getResistance() == null || exercise.getResistance().isBlank()) {
                exercise.setResistance(exercise.getEquipmentNote());
            }
            exercise.setNextTarget(exercise.getProgressionAlt() + " after completing all sets at the current target with controlled form.");
            pastSessions.stream()
                    .filter(previous -> "COMPLETED".equals(previous.getStatus())
                            && previous.getSessionDate() != null
                            && previous.getSessionDate().isBefore(session.getSessionDate()))
                    .flatMap(previous -> previous.getExercises().stream()
                            .filter(previousExercise -> exercise.getExerciseCode().equals(previousExercise.getExerciseCode())
                                    && !previousExercise.getCompletedSets().isEmpty())
                            .map(previousExercise -> Map.entry(previous, previousExercise)))
                    .findFirst()
                    .ifPresent(previous -> {
                        String values = previous.getValue().getCompletedSets().stream()
                                .map(set -> Integer.toString(set.getValue()))
                                .collect(java.util.stream.Collectors.joining(", "));
                        exercise.setPreviousPerformance(previous.getKey().getSessionDate() + " · "
                                + values + " " + previous.getValue().getUnit());
                    });
        }
    }

    private String sectorForFocus(String focus) {
        return switch (focus) {
            case "PUSH" -> "PUSH";
            case "PULL_BACK" -> "PULL";
            case "LOWER_BODY" -> "LEGS";
            case "CORE" -> "CORE";
            case "FULL_BODY" -> "FULL_BODY";
            case "CARDIO_CORE" -> "CARDIO";
            case "ACTIVE_RECOVERY" -> "RECOVERY";
            case "REST" -> "REST";
            default -> null;
        };
    }

    private String scheduledSector(PhysicalProgressState state, String day, String defaultFocus) {
        Map<String, String> sectors = state.getWeeklyWorkoutSectors();
        String sector = sectors == null ? null : sectors.get(day);
        if (sector != null && SECTORS.contains(sector.toUpperCase(Locale.ROOT))) {
            return sector.toUpperCase(Locale.ROOT);
        }
        return sectorForFocus(defaultFocus);
    }

    private String focusForSector(String sector) {
        return switch (sector) {
            case "PUSH" -> "PUSH";
            case "PULL" -> "PULL_BACK";
            case "LEGS" -> "LOWER_BODY";
            case "CORE" -> "CORE";
            case "FULL_BODY" -> "FULL_BODY";
            case "CARDIO" -> "CARDIO_CORE";
            case "RECOVERY" -> "ACTIVE_RECOVERY";
            default -> "REST";
        };
    }

    private List<Map<String, String>> getDashboardCalendar(PhysicalProgressState state, LocalDate today) {
        List<Map<String, String>> calendar = new ArrayList<>();
        for (String row : WEEKLY_TEMPLATE) {
            String[] parts = row.split(":");
            String day = parts[0];
            String sector = scheduledSector(state, day, parts[1]);
            Map<String, String> startTimes = state.getWeeklyWorkoutStartTimes();
            String startTime = startTimes == null ? null : startTimes.get(day);
            calendar.add(Map.of(
                    "day", day,
                    "focusType", focusForSector(sector),
                    "sector", sector,
                    "startTime", startTime == null ? "" : startTime,
                    "muscles", parts[2],
                    "isToday", String.valueOf(day.equals(today.getDayOfWeek().name()))
            ));
        }
        return calendar;
    }

    private List<String> parseEquipment(Map<String, Object> req, PhysicalProgressState state) {
        List<String> selected = new ArrayList<>();
        if (req.get("availableEquipment") instanceof List<?> rawItems) {
            for (Object raw : rawItems) {
                String item = raw.toString().trim().toUpperCase(Locale.ROOT);
                if (!EQUIPMENT.contains(item)) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "Unsupported equipment selection: " + item);
                }
                if (!selected.contains(item)) selected.add(item);
            }
        } else {
            if (Boolean.TRUE.equals(req.get("hasSafePullupBar"))) selected.add("PULLUP_BAR");
            if (Boolean.TRUE.equals(req.get("hasStableChair"))) selected.add("STABLE_CHAIR");
            if (Boolean.TRUE.equals(req.get("hasMat"))) selected.add("MAT");
            if (req.get("hasSafePullupBar") == null && state.getAvailableEquipment() != null) {
                selected.addAll(state.getAvailableEquipment().stream().filter(EQUIPMENT::contains).toList());
            }
        }
        return selected;
    }

    private void validateWorkoutSlot(String userId, String day, String startTime, String endTime) {
        String dayGroup = switch (day) {
            case "SATURDAY" -> "SATURDAY";
            case "SUNDAY" -> "SUNDAY";
            default -> "WEEKDAY";
        };
        int workoutStart = LocalTime.parse(startTime, SCHEDULE_TIME_FORMAT).getHour() * 60
                + LocalTime.parse(startTime, SCHEDULE_TIME_FORMAT).getMinute();
        int workoutEnd = LocalTime.parse(endTime, SCHEDULE_TIME_FORMAT).getHour() * 60
                + LocalTime.parse(endTime, SCHEDULE_TIME_FORMAT).getMinute();
        for (var activity : scheduleActivityRepository.findByUserIdAndDayGroupOrderByStartTimeAsc(userId, dayGroup)) {
            if (!activity.isEnabled() || activity.getStartTime() == null || activity.getEndTime() == null) continue;
            if ("FLEXIBLE_DEV".equals(activity.getCategory()) || activity.isFlexibleSlot()) continue;
            int activityStart = LocalTime.parse(activity.getStartTime(), SCHEDULE_TIME_FORMAT).toSecondOfDay() / 60;
            int activityEnd = LocalTime.parse(activity.getEndTime(), SCHEDULE_TIME_FORMAT).toSecondOfDay() / 60;
            boolean overlaps = activityEnd > activityStart
                    ? workoutStart < activityEnd && activityStart < workoutEnd
                    : workoutStart < 1440 && activityStart < workoutEnd
                        || workoutStart < activityEnd && 0 < workoutEnd;
            if (overlaps) {
                throw new BusinessException(HttpStatus.CONFLICT,
                        "Workout time overlaps with your scheduled activity: " + activity.getTitle() + ".");
            }
        }
    }

    private void applyDifficultyTier(TrainingSession session, String tier) {
        String normalized = DIFFICULTY_TIERS.contains(tier) ? tier : "BEGINNER";
        session.setDifficultyTier(normalized);
        if (isRecoveryFocus(session.getFocusType())) return;

        int sets = switch (normalized) {
            case "INTERMEDIATE", "ADVANCED" -> 3;
            case "EXPERT", "IMPOSSIBLE" -> 4;
            default -> 2;
        };
        int progression = switch (normalized) {
            case "INTERMEDIATE" -> 1;
            case "ADVANCED" -> 2;
            case "EXPERT" -> 3;
            case "IMPOSSIBLE" -> 4;
            default -> 0;
        };
        for (TrainingSession.SessionExercise exercise : session.getExercises()) {
            exercise.setSets(sets);
            if ("reps".equals(exercise.getUnit())) {
                int target = Math.min(40, exercise.getTargetMinReps() + progression);
                exercise.setTargetMinReps(target);
                String qualifier = exercise.getTargetReps() == null ? "controlled reps"
                        : exercise.getTargetReps().replaceFirst("^\\d+(?:-\\d+)?\\s*", "").trim();
                if (qualifier.isBlank()) qualifier = "controlled reps";
                exercise.setTargetReps(target + "-" + Math.min(45, target + 4) + " " + qualifier);
            } else if ("seconds".equals(exercise.getUnit())) {
                int target = Math.min(120, exercise.getTargetMinReps() + progression * 5);
                exercise.setTargetMinReps(target);
                exercise.setTargetReps(target + "-" + Math.min(130, target + 10) + " seconds");
            }
        }
    }

    private TrainingSession.SessionExercise mobilityOpenBookExercise() {
        TrainingSession.SessionExercise e = new TrainingSession.SessionExercise();
        e.setExerciseCode("OPEN_BOOK");
        e.setName("Thoracic Open-Book Rotation");
        e.setLadderType("MOBILITY");
        e.setProgressionStage(1);
        e.setPrimaryMuscles("Thoracic Spine, Chest Opener");
        e.setSupportingMuscles("Shoulders, Hip Mobility");
        e.setStartingPosition("Lie on side, knees bent to 90°, arms stacked in front.");
        e.setSteps(List.of("Rotate top arm slowly open across body.", "Follow hand gently with eyes.", "Exhale softly and return to start."));
        e.setBreathing("Slow exhale as you open chest.");
        e.setSets(2);
        e.setTargetReps("6 slow reps per side");
        e.setTargetMinReps(5);
        e.setUnit("reps");
        e.setRestSeconds(30);
        e.setBeginnerAlt("Smaller pain-free rotation arc");
        e.setProgressionAlt("Hold open position 3 calm breaths");
        e.setCommonMistakes("Forcing knees off the floor or bouncing.");
        e.setSafetyNotes("Never force painful stretches.");
        e.setEquipmentNote("No equipment required (optional mat).");
        return e;
    }

    private int parseInt(Object v, int fallback) {
        try { return Integer.parseInt(v.toString()); } catch (Exception e) { return fallback; }
    }

    private Integer parseIntOrNull(Object v) {
        if (v == null || v.toString().isBlank()) return null;
        try { return Integer.parseInt(v.toString()); } catch (Exception e) { return null; }
    }
}
