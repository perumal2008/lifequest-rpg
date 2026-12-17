package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.WorkoutRecord;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.repository.WorkoutRecordRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class FitnessService {

    public static final String MEDICAL_SAFETY_WARNING =
            "Safety Notice: Warm up before starting and stay within controlled effort—never force dangerous maximal loads. " +
            "Stop immediately and seek appropriate medical help if you experience sharp pain, chest pain, dizziness, or unusual breathlessness.";

    private final WorkoutRecordRepository workoutRepository;
    private final XpLedgerService xpLedgerService;
    private final AchievementService achievementService;
    private final AuditLogService auditLogService;

    public FitnessService(WorkoutRecordRepository workoutRepository,
                          XpLedgerService xpLedgerService,
                          AchievementService achievementService,
                          AuditLogService auditLogService) {
        this.workoutRepository = workoutRepository;
        this.xpLedgerService = xpLedgerService;
        this.achievementService = achievementService;
        this.auditLogService = auditLogService;
    }

    public WorkoutRecord getReadiness(String userId) {
        return workoutRepository.findFirstByUserIdAndRecordTypeOrderByCreatedAtDesc(userId, "READINESS_PROFILE")
                .orElse(null);
    }

    public WorkoutRecord saveReadiness(String userId, RpgDtos.FitnessReadinessRequest req) {
        WorkoutRecord record = workoutRepository.findFirstByUserIdAndRecordTypeOrderByCreatedAtDesc(userId, "READINESS_PROFILE")
                .orElseGet(WorkoutRecord::new);

        WorkoutRecord.FitnessReadiness readiness = new WorkoutRecord.FitnessReadiness();
        readiness.setFitnessExperience(req.fitnessExperience().trim().toUpperCase(Locale.ROOT));
        readiness.setCurrentAbility(req.currentAbility().trim());
        readiness.setAvailableEquipment(req.availableEquipment() != null ? req.availableEquipment() : List.of("Bodyweight"));
        readiness.setAvailableTrainingDaysPerWeek(req.availableTrainingDaysPerWeek() != null ? req.availableTrainingDaysPerWeek() : 3);
        readiness.setTrainingDurationMinutes(req.trainingDurationMinutes() != null ? req.trainingDurationMinutes() : 30);
        readiness.setFitnessGoals(req.fitnessGoals() != null ? req.fitnessGoals() : List.of("General conditioning"));
        readiness.setPhysicalLimitations(req.physicalLimitations() != null && !req.physicalLimitations().isBlank()
                ? req.physicalLimitations().trim() : "None reported");
        readiness.setAssessedAt(Instant.now());

        record.setUserId(userId);
        record.setRecordType("READINESS_PROFILE");
        record.setReadiness(readiness);
        record.setSafetyNotice(MEDICAL_SAFETY_WARNING);
        record.setCreatedAt(record.getCreatedAt() != null ? record.getCreatedAt() : Instant.now());

        WorkoutRecord saved = workoutRepository.save(record);
        auditLogService.record(userId, "FITNESS_READINESS_UPDATED", "workouts", saved.getId(),
                "Updated readiness profile (" + readiness.getFitnessExperience() + ")");
        return saved;
    }

    public List<WorkoutRecord> listWorkouts(String userId) {
        return workoutRepository.findByUserIdAndRecordTypeOrderByCreatedAtDesc(userId, "WORKOUT_MISSION");
    }

    public WorkoutRecord generateWorkout(String userId, RpgDtos.GenerateWorkoutRequest req) {
        WorkoutRecord readinessDoc = getReadiness(userId);
        if (readinessDoc == null || readinessDoc.getReadiness() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Fitness readiness assessment must be completed before generating workouts.");
        }

        WorkoutRecord.FitnessReadiness readiness = readinessDoc.getReadiness();
        Enums.WorkoutFocus focus = req != null && req.focusCategory() != null
                ? req.focusCategory() : Enums.WorkoutFocus.STRENGTH;

        String exp = readiness.getFitnessExperience() != null
                ? readiness.getFitnessExperience().toUpperCase(Locale.ROOT) : "BEGINNER";
        String difficulty = exp.equals("INTERMEDIATE") || exp.equals("EXPERIENCED") ? "MODERATE" : "BEGINNER";
        int duration = readiness.getTrainingDurationMinutes() != null ? readiness.getTrainingDurationMinutes() : 30;
        boolean hasLimitations = readiness.getPhysicalLimitations() != null
                && !readiness.getPhysicalLimitations().equalsIgnoreCase("None reported")
                && !readiness.getPhysicalLimitations().equalsIgnoreCase("None");

        List<WorkoutRecord.ExerciseItem> exercises = buildProgressiveExercises(focus, difficulty, hasLimitations);

        WorkoutRecord workout = new WorkoutRecord();
        workout.setUserId(userId);
        workout.setRecordType("WORKOUT_MISSION");
        workout.setFocusCategory(focus);
        workout.setDifficulty(difficulty);
        workout.setTitle(focus.name().charAt(0) + focus.name().substring(1).toLowerCase(Locale.ROOT)
                + " Progression Session (" + duration + " min)");
        workout.setWarmup("5 minutes: gentle neck/shoulder circles, cat-cow spine mobility, hip hinges, and brisk marching in place.");
        workout.setExercises(exercises);
        workout.setCooldownAndRecovery(
                "5 minutes slow nasal breathing + static stretching (calves, hamstrings, chest). " +
                "Honor scheduled rest days (" + (7 - Math.min(7, readiness.getAvailableTrainingDaysPerWeek())) + " rest/recovery day(s) per week).");
        workout.setSafetyNotice(MEDICAL_SAFETY_WARNING + (hasLimitations
                ? " Modified gently for reported limitation: " + readiness.getPhysicalLimitations() : ""));
        workout.setCompletionCriteria("Complete warm-up, prescribed sets at controlled form (RPE 6-7/10), and cooldown; log session notes.");
        workout.setXpReward(focus == Enums.WorkoutFocus.RECOVERY ? 20L : (difficulty.equals("BEGINNER") ? 25L : 35L));
        workout.setStatus(Enums.WorkoutStatus.AVAILABLE);
        workout.setCreatedAt(Instant.now());

        return workoutRepository.save(workout);
    }

    private List<WorkoutRecord.ExerciseItem> buildProgressiveExercises(Enums.WorkoutFocus focus, String difficulty, boolean conservative) {
        List<WorkoutRecord.ExerciseItem> list = new ArrayList<>();
        int sets = difficulty.equals("BEGINNER") || conservative ? 2 : 3;
        switch (focus) {
            case STRENGTH -> {
                list.add(ex("Incline / Standard Push-Ups", sets, conservative ? "6-8 controlled reps" : "8-12 reps", 60, difficulty,
                        "Brace core, keep elbows at 45 degrees, lower under 2-second control. Use wall or elevated surface if needed."));
                list.add(ex("Bodyweight Box or Air Squats", sets, "10-12 reps", 60, difficulty,
                        "Feet shoulder-width apart, sit hips back, keep knees aligned over toes and heels grounded."));
                list.add(ex("Doorframe / Towel Inverted Row or Superman Pull", sets, "8-10 reps", 60, difficulty,
                        "Squeeze shoulder blades cleanly without shrugging neck."));
            }
            case CARDIO -> {
                list.add(ex("Brisk Zone-2 Walk or Step Jacks", sets, "5 minutes", 45, difficulty,
                        "Maintain conversational breathing pace without gasping."));
                list.add(ex("Low-Impact Marching High Knees", sets, "45 seconds", 45, difficulty,
                        "Lift knees smoothly with upright posture and soft landings."));
            }
            case ENDURANCE -> {
                list.add(ex("Steady-State Cycling / Jog / Fast Walk", 1, conservative ? "15 minutes" : "20 minutes", 60, difficulty,
                        "Target steady aerobic effort where full sentences remain speakable."));
                list.add(ex("Tempo Step-Ups (low step)", sets, "10 reps per leg", 45, difficulty,
                        "Drive through the whole foot, step down quietly."));
            }
            case CORE -> {
                list.add(ex("Dead Bug", sets, "8 reps per side", 45, difficulty,
                        "Press lower back gently into floor while extending opposite arm and leg slowly."));
                list.add(ex("Forearm or Elevated Plank", sets, "20-35 seconds", 45, difficulty,
                        "Keep ribs tucked and glutes engaged; stop before lower back sags."));
                list.add(ex("Glute Bridge", sets, "12 reps", 45, difficulty,
                        "Lift hips via glutes with 1-second pause at top without overarching spine."));
            }
            case MOBILITY, FLEXIBILITY -> {
                list.add(ex("Thoracic Open-Book Rotation", 2, "6 slow reps per side", 30, "BEGINNER",
                        "Move within pain-free range while exhaling into rotation."));
                list.add(ex("90/90 Hip Switch & Ankle Dorsiflexion Rocks", 2, "8 slow reps", 30, "BEGINNER",
                        "Keep torso tall and move smoothly without bouncing."));
            }
            case RECOVERY -> {
                list.add(ex("Restorative Walk & Diaphragmatic Breathing", 1, "12-15 minutes easy walk + 4-6 breathing", 30, "BEGINNER",
                        "Focus on recovery, hydration, and light circulation without strain."));
            }
        }
        return list;
    }

    private WorkoutRecord.ExerciseItem ex(String name, int sets, String reps, int rest, String diff, String technique) {
        WorkoutRecord.ExerciseItem item = new WorkoutRecord.ExerciseItem();
        item.setName(name);
        item.setSets(sets);
        item.setRepsOrDuration(reps);
        item.setRestSeconds(rest);
        item.setDifficulty(diff);
        item.setTechniqueInstructions(technique);
        return item;
    }

    public Map<String, Object> completeWorkout(String userId, String workoutId, RpgDtos.CompleteWorkoutRequest req) {
        WorkoutRecord workout = workoutRepository.findByIdAndUserId(workoutId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Workout mission not found"));

        if (workout.getStatus() == Enums.WorkoutStatus.COMPLETED) {
            throw new BusinessException(HttpStatus.CONFLICT, "Workout already completed; duplicate XP blocked");
        }

        XpTransaction tx = xpLedgerService.awardVerifiedXp(
                userId,
                null,
                workout.getId(),
                Enums.ActivityCategory.FITNESS,
                workout.getXpReward(),
                req.completionEvidence(),
                req.clientSyncId(),
                "Completed workout: " + workout.getTitle()
        );

        workout.setStatus(Enums.WorkoutStatus.COMPLETED);
        workout.setCompletionEvidence(req.completionEvidence().trim());
        workout.setCompletedAt(Instant.now());
        WorkoutRecord saved = workoutRepository.save(workout);

        var unlocked = achievementService.evaluateAndUnlock(userId);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("workout", saved);
        res.put("xpTransaction", tx);
        res.put("newlyUnlockedAchievements", unlocked);
        return res;
    }
}
