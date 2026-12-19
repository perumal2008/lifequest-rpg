package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.PhysicalStatusRecord;
import com.perumal.lifequest.model.WorkoutRecord;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.repository.PhysicalStatusRepository;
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
    private final PhysicalStatusRepository physicalStatusRepository;
    private final XpLedgerService xpLedgerService;
    private final AchievementService achievementService;
    private final AuditLogService auditLogService;

    public FitnessService(WorkoutRecordRepository workoutRepository,
                          PhysicalStatusRepository physicalStatusRepository,
                          XpLedgerService xpLedgerService,
                          AchievementService achievementService,
                          AuditLogService auditLogService) {
        this.workoutRepository = workoutRepository;
        this.physicalStatusRepository = physicalStatusRepository;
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
        WorkoutRecord.FitnessReadiness readiness = readinessDoc != null ? readinessDoc.getReadiness() : null;
        PhysicalStatusRecord phys = physicalStatusRepository.findByUserId(userId).orElse(null);

        String requestedLevel = req != null && req.physicalLevel() != null && !req.physicalLevel().isBlank()
                ? req.physicalLevel().trim().toUpperCase(Locale.ROOT) : null;
        String savedPhysLevel = phys != null && phys.getTrainingLevel() != null && !phys.getTrainingLevel().isBlank()
                ? phys.getTrainingLevel().trim().toUpperCase(Locale.ROOT) : null;
        String readinessExp = readiness != null && readiness.getFitnessExperience() != null
                ? readiness.getFitnessExperience().trim().toUpperCase(Locale.ROOT) : null;

        if (requestedLevel == null && savedPhysLevel == null && readinessExp == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Please set your physical level (Beginner / Intermediate / Advanced / Expert) before generating workouts.");
        }

        String rawLevel = requestedLevel != null ? requestedLevel : (savedPhysLevel != null ? savedPhysLevel : readinessExp);
        String difficulty = normalizePhysicalLevel(rawLevel);

        Enums.WorkoutFocus focus = req != null && req.focusCategory() != null
                ? req.focusCategory() : Enums.WorkoutFocus.STRENGTH;

        int duration = readiness != null && readiness.getTrainingDurationMinutes() != null
                ? readiness.getTrainingDurationMinutes()
                : (phys != null && phys.getPreferredDurationMinutes() != null ? phys.getPreferredDurationMinutes() : defaultDurationForLevel(difficulty));
        int trainingDays = readiness != null && readiness.getAvailableTrainingDaysPerWeek() != null
                ? readiness.getAvailableTrainingDaysPerWeek()
                : (phys != null && phys.getDaysAvailablePerWeek() != null ? phys.getDaysAvailablePerWeek() : 3);
        String limitationText = readiness != null && readiness.getPhysicalLimitations() != null && !readiness.getPhysicalLimitations().isBlank()
                ? readiness.getPhysicalLimitations().trim()
                : (phys != null && phys.getLimitationsOrInjuries() != null ? phys.getLimitationsOrInjuries().trim() : "");
        boolean hasLimitations = !limitationText.isBlank()
                && !limitationText.equalsIgnoreCase("None reported")
                && !limitationText.equalsIgnoreCase("None");

        // Safety cap: if injuries/limitations are reported, step intensity down conservatively
        String effectiveDifficulty = hasLimitations && (difficulty.equals("ADVANCED") || difficulty.equals("EXPERT"))
                ? "INTERMEDIATE" : difficulty;

        List<WorkoutRecord.ExerciseItem> exercises = buildProgressiveExercises(focus, effectiveDifficulty, hasLimitations);

        WorkoutRecord workout = new WorkoutRecord();
        workout.setUserId(userId);
        workout.setRecordType("WORKOUT_MISSION");
        workout.setFocusCategory(focus);
        workout.setDifficulty(effectiveDifficulty);
        workout.setTitle(formatLevel(effectiveDifficulty) + " " + formatFocus(focus)
                + " Session (" + duration + " min)");
        workout.setWarmup(warmupForLevel(effectiveDifficulty));
        workout.setExercises(exercises);
        workout.setCooldownAndRecovery(
                "5 minutes slow nasal breathing + static stretching (calves, hamstrings, chest). " +
                "Honor scheduled rest days (" + (7 - Math.min(7, trainingDays)) + " rest/recovery day(s) per week).");
        workout.setSafetyNotice(MEDICAL_SAFETY_WARNING + (hasLimitations
                ? " Adjusted conservatively from " + rawLevel + " to " + effectiveDifficulty + " for reported limitation: " + limitationText : ""));
        workout.setCompletionCriteria("Complete warm-up, prescribed sets at controlled form ("
                + rpeForLevel(effectiveDifficulty) + "), and cooldown; log session notes.");
        workout.setXpReward(focus == Enums.WorkoutFocus.RECOVERY ? 20L : xpForLevel(effectiveDifficulty));
        workout.setStatus(Enums.WorkoutStatus.AVAILABLE);
        workout.setCreatedAt(Instant.now());

        return workoutRepository.save(workout);
    }

    private String normalizePhysicalLevel(String raw) {
        if (raw == null) return "BEGINNER";
        return switch (raw.toUpperCase(Locale.ROOT)) {
            case "INTERMEDIATE", "MODERATE" -> "INTERMEDIATE";
            case "ADVANCED", "EXPERIENCED" -> "ADVANCED";
            case "EXPERT", "ELITE" -> "EXPERT";
            default -> "BEGINNER";
        };
    }

    private int defaultDurationForLevel(String level) {
        return switch (level) {
            case "INTERMEDIATE" -> 35;
            case "ADVANCED" -> 45;
            case "EXPERT" -> 50;
            default -> 25;
        };
    }

    private long xpForLevel(String level) {
        return switch (level) {
            case "INTERMEDIATE" -> 30L;
            case "ADVANCED" -> 40L;
            case "EXPERT" -> 45L;
            default -> 25L;
        };
    }

    private String rpeForLevel(String level) {
        return switch (level) {
            case "INTERMEDIATE" -> "RPE 6-7/10";
            case "ADVANCED" -> "RPE 7-8/10";
            case "EXPERT" -> "RPE 7.5-8.5/10 non-maximal";
            default -> "RPE 5-6/10";
        };
    }

    private String warmupForLevel(String level) {
        return switch (level) {
            case "ADVANCED", "EXPERT" -> "7 minutes: dynamic thoracic rotations, leg swings, scapular push-ups, glute bridges, and progressive tempo squats.";
            case "INTERMEDIATE" -> "6 minutes: shoulder circles, cat-cow mobility, world's greatest stretch, hip hinges, and light jumping/step jacks.";
            default -> "5 minutes: gentle neck/shoulder circles, cat-cow spine mobility, hip hinges, and brisk marching in place.";
        };
    }

    private String formatLevel(String level) {
        return level.charAt(0) + level.substring(1).toLowerCase(Locale.ROOT);
    }

    private String formatFocus(Enums.WorkoutFocus focus) {
        return focus.name().charAt(0) + focus.name().substring(1).toLowerCase(Locale.ROOT);
    }

    private List<WorkoutRecord.ExerciseItem> buildProgressiveExercises(Enums.WorkoutFocus focus, String level, boolean conservative) {
        List<WorkoutRecord.ExerciseItem> list = new ArrayList<>();
        int sets = switch (level) {
            case "EXPERT" -> conservative ? 3 : 4;
            case "ADVANCED" -> conservative ? 3 : 4;
            case "INTERMEDIATE" -> conservative ? 2 : 3;
            default -> 2;
        };
        int rest = switch (level) {
            case "EXPERT" -> 90;
            case "ADVANCED" -> 75;
            case "INTERMEDIATE" -> 60;
            default -> 60;
        };

        switch (focus) {
            case STRENGTH -> {
                if (level.equals("EXPERT")) {
                    list.add(ex("Archer or Decline Tempo Push-Ups", sets, "8-12 reps (3-1-1 tempo)", rest, level,
                            "Slow 3-second lowering, tight hollow body, controlled press with full lockout."));
                    list.add(ex("Bulgarian Split Squats or Assisted Pistol Squats", sets, "8-10 reps per leg", rest, level,
                            "Stay tall, track knee smoothly over toes, drive through full foot."));
                    list.add(ex("Strict Pull-Ups or Weighted Inverted Rows", sets, "6-10 controlled reps", rest, level,
                            "Dead hang start, chest toward bar, lower smoothly without swinging."));
                } else if (level.equals("ADVANCED")) {
                    list.add(ex("Decline or Diamond Push-Ups", sets, "10-14 reps", rest, level,
                            "Brace glutes and core, elbows controlled, smooth 2-second eccentric."));
                    list.add(ex("Reverse Lunges / Split Squats", sets, "10-12 reps per leg", rest, level,
                            "Step back under control, gentle front-shin load, drive up cleanly."));
                    list.add(ex("Pull-Up Negatives or Feet-Elevated Inverted Rows", sets, "8-10 reps", rest, level,
                            "Full shoulder retraction at top and controlled 3-second descent."));
                } else if (level.equals("INTERMEDIATE")) {
                    list.add(ex("Standard Push-Ups", sets, "10-14 reps", rest, level,
                            "Keep straight line head-to-heels, elbows at 45 degrees, lower under 2-second control."));
                    list.add(ex("Bodyweight Squats (Tempo)", sets, "12-15 reps", rest, level,
                            "Sit hips back to parallel, chest tall, knees aligned over toes."));
                    list.add(ex("Doorframe / Towel Inverted Rows", sets, "10-12 reps", rest, level,
                            "Squeeze shoulder blades cleanly without shrugging neck."));
                } else {
                    list.add(ex("Wall or Incline Push-Ups", sets, conservative ? "6-8 controlled reps" : "8-10 reps", rest, level,
                            "Brace core, keep elbows at 45 degrees, lower under 2-second control on an elevated surface."));
                    list.add(ex("Box / Chair Air Squats", sets, "10-12 reps", rest, level,
                            "Feet shoulder-width apart, tap seat gently, heels grounded."));
                    list.add(ex("Towel Isometric Row or Superman Pull", sets, "8-10 reps", rest, level,
                            "Squeeze shoulder blades smoothly without straining lower back."));
                }
            }
            case CARDIO -> {
                if (level.equals("EXPERT")) {
                    list.add(ex("Aerobic Threshold Intervals (Run/Cycle/Row)", sets, "2 min brisk / 1 min easy", 60, level,
                            "Controlled hard effort staying short of maximal sprint; keep posture upright."));
                    list.add(ex("Jump Rope or Low-Impact Fast Footwork", sets, "90 seconds", 45, level,
                            "Soft elastic landings on balls of feet with steady nasal recovery between rounds."));
                } else if (level.equals("ADVANCED")) {
                    list.add(ex("Tempo Run / Fast Cycle Intervals", sets, "90 sec brisk / 60 sec easy", 60, level,
                            "Hard-but-repeatable aerobic pace across every set without collapsing form."));
                    list.add(ex("Mountain Climbers or Crisp Jumping Jacks", sets, "60 seconds", 45, level,
                            "Brace core steadily and land softly."));
                } else if (level.equals("INTERMEDIATE")) {
                    list.add(ex("Steady Brisk Jog or Fast Power Walk", sets, "6 minutes", 60, level,
                            "Rhythmic breathing; maintain steady conversational-plus pace."));
                    list.add(ex("Low-Impact Step Jacks / Skater Steps", sets, "60 seconds", 45, level,
                            "Quick light feet with upright torso."));
                } else {
                    list.add(ex("Brisk Zone-2 Walk or Gentle Step Jacks", sets, "5 minutes", 45, level,
                            "Maintain comfortable conversational breathing without gasping."));
                    list.add(ex("Low-Impact Marching High Knees", sets, "45 seconds", 45, level,
                            "Lift knees smoothly with upright posture and soft landings."));
                }
            }
            case ENDURANCE -> {
                if (level.equals("EXPERT")) {
                    list.add(ex("Progressive Long Aerobic Run / Cycle", 1, conservative ? "30 minutes" : "45 minutes", 60, level,
                            "Steady Zone 2–3 endurance pace with relaxed shoulders and even cadence."));
                    list.add(ex("Loaded or Single-Leg Step-Ups", sets, "12 reps per leg", 60, level,
                            "Quiet controlled step-down, full hip extension at top."));
                } else if (level.equals("ADVANCED")) {
                    list.add(ex("Sustained Aerobic Run / Cycle", 1, conservative ? "25 minutes" : "35 minutes", 60, level,
                            "Even splits throughout; avoid early pacing spikes."));
                    list.add(ex("Alternating Tempo Step-Ups", sets, "12 reps per leg", 45, level,
                            "Drive through the whole foot with minimal push from trailing leg."));
                } else if (level.equals("INTERMEDIATE")) {
                    list.add(ex("Steady-State Jog / Fast Walk", 1, conservative ? "20 minutes" : "25 minutes", 60, level,
                            "Target steady aerobic effort where short phrases remain speakable."));
                    list.add(ex("Tempo Step-Ups (low step)", sets, "10 reps per leg", 45, level,
                            "Drive through the whole foot, step down quietly."));
                } else {
                    list.add(ex("Easy Steady Walk / Light Cycling", 1, "15 minutes", 60, level,
                            "Full sentences easily speakable; build consistency before speed."));
                    list.add(ex("Gentle Low Step-Ups", 2, "8 reps per leg", 60, level,
                            "Hold rail for balance if helpful and control every descent."));
                }
            }
            case CORE -> {
                if (level.equals("ADVANCED") || level.equals("EXPERT")) {
                    list.add(ex("Hollow Body Hold", sets, level.equals("EXPERT") ? "40-50 seconds" : "30-40 seconds", 45, level,
                            "Glue lower back into mat, ribs down, legs extended only as low as control allows."));
                    list.add(ex("Side Plank with Leg Lift or Rotation", sets, "30-45 seconds per side", 45, level,
                            "Keep hips stacked high with steady breathing."));
                    list.add(ex("Hanging Knee/Leg Raises or Slow Bicycle Crunches", sets, "12-15 controlled reps", 60, level,
                            "Eliminate momentum; curl pelvis smoothly."));
                } else if (level.equals("INTERMEDIATE")) {
                    list.add(ex("Dead Bug (Slow Eccentric)", sets, "10 reps per side", 45, level,
                            "Press lower back gently into floor while extending opposite arm and leg."));
                    list.add(ex("Forearm Plank", sets, "35-45 seconds", 45, level,
                            "Keep ribs tucked and glutes engaged; stop before lower back sags."));
                    list.add(ex("Single-Leg or Marching Glute Bridge", sets, "10 reps per side", 45, level,
                            "Keep pelvis level throughout."));
                } else {
                    list.add(ex("Dead Bug (Bent Knee)", 2, "8 reps per side", 45, level,
                            "Press lower back gently into mat and exhale as you extend."));
                    list.add(ex("Elevated or Knee Plank", 2, "20-30 seconds", 45, level,
                            "Keep torso neutral; stop before back arches."));
                    list.add(ex("Glute Bridge", 2, "12 reps", 45, level,
                            "Lift hips smoothly with 1-second squeeze at top."));
                }
            }
            case MOBILITY, FLEXIBILITY -> {
                int mobSets = level.equals("ADVANCED") || level.equals("EXPERT") ? 3 : 2;
                list.add(ex("Thoracic Open-Book Rotation", mobSets, "8 slow reps per side", 30, level,
                        "Move within pain-free range while exhaling into rotation."));
                list.add(ex("90/90 Hip Switch & Ankle Dorsiflexion Rocks", mobSets, "8-10 slow reps", 30, level,
                        "Keep torso tall and move smoothly without bouncing."));
                if (level.equals("ADVANCED") || level.equals("EXPERT")) {
                    list.add(ex("World's Greatest Stretch + Shoulder CARs", mobSets, "5 slow reps per side", 30, level,
                            "Full controlled articular circles maintaining steady trunk tension."));
                }
            }
            case RECOVERY -> {
                list.add(ex("Restorative Walk & Diaphragmatic Breathing", 1,
                        level.equals("BEGINNER") ? "12-15 minutes easy walk" : "18-20 minutes easy walk + 4-6 breathing",
                        30, "BEGINNER",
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
