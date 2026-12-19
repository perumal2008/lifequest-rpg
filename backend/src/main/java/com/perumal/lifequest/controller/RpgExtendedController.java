package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.model.AcademicRecord;
import com.perumal.lifequest.model.GovExamRecord;
import com.perumal.lifequest.model.GovJobRecord;
import com.perumal.lifequest.model.PhysicalStatusRecord;
import com.perumal.lifequest.model.PlayerResourceStatus;
import com.perumal.lifequest.repository.AcademicRecordRepository;
import com.perumal.lifequest.repository.GovExamRepository;
import com.perumal.lifequest.repository.GovJobRepository;
import com.perumal.lifequest.repository.PhysicalStatusRepository;
import com.perumal.lifequest.repository.PlayerResourceStatusRepository;
import com.perumal.lifequest.service.AuditLogService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/rpg-status")
public class RpgExtendedController {

    private final PlayerResourceStatusRepository resourceRepository;
    private final PhysicalStatusRepository physicalRepository;
    private final AcademicRecordRepository academicRepository;
    private final GovExamRepository govExamRepository;
    private final GovJobRepository govJobRepository;
    private final AuditLogService auditLogService;

    public RpgExtendedController(PlayerResourceStatusRepository resourceRepository,
                                 PhysicalStatusRepository physicalRepository,
                                 AcademicRecordRepository academicRepository,
                                 GovExamRepository govExamRepository,
                                 GovJobRepository govJobRepository,
                                 AuditLogService auditLogService) {
        this.resourceRepository = resourceRepository;
        this.physicalRepository = physicalRepository;
        this.academicRepository = academicRepository;
        this.govExamRepository = govExamRepository;
        this.govJobRepository = govJobRepository;
        this.auditLogService = auditLogService;
    }

    // --- 1. Gamified Resource Indicators (HP, MP, Stamina, Energy, Focus) ---

    @GetMapping("/resources")
    public ResponseEntity<ApiResponse<PlayerResourceStatus>> getResources() {
        String userId = auditLogService.currentUserId();
        PlayerResourceStatus status = resourceRepository.findByUserId(userId).orElseGet(() -> {
            PlayerResourceStatus empty = new PlayerResourceStatus();
            empty.setUserId(userId);
            return empty;
        });
        return ResponseEntity.ok(ApiResponse.ok(status));
    }

    @PutMapping("/resources")
    public ResponseEntity<ApiResponse<PlayerResourceStatus>> updateResources(@RequestBody PlayerResourceStatus req) {
        String userId = auditLogService.currentUserId();
        PlayerResourceStatus current = resourceRepository.findByUserId(userId).orElseGet(() -> {
            PlayerResourceStatus created = new PlayerResourceStatus();
            created.setUserId(userId);
            return created;
        });

        current.setSleepQuality(clamp(req.getSleepQuality()));
        current.setPerceivedEnergy(clamp(req.getPerceivedEnergy()));
        current.setStressLevel(clamp(req.getStressLevel()));
        current.setPhysicalFatigue(clamp(req.getPhysicalFatigue()));
        current.setRecoveryFeeling(clamp(req.getRecoveryFeeling()));
        current.setStudyFocus(clamp(req.getStudyFocus()));
        current.setNote(req.getNote());

        Integer invFatigue = current.getPhysicalFatigue() != null ? 100 - current.getPhysicalFatigue() : null;
        Integer invStress = current.getStressLevel() != null ? 100 - current.getStressLevel() : null;

        current.setHp(avg(current.getSleepQuality(), current.getRecoveryFeeling(), invFatigue));
        current.setMp(avg(current.getStudyFocus(), invStress, current.getSleepQuality()));
        current.setStamina(avg(current.getPerceivedEnergy(), invFatigue));
        current.setEnergy(avg(current.getPerceivedEnergy(), current.getSleepQuality()));
        current.setFocus(avg(current.getStudyFocus(), invStress));
        current.setUpdatedAt(Instant.now());

        PlayerResourceStatus saved = resourceRepository.save(current);
        auditLogService.record(userId, "RESOURCE_STATUS_UPDATED", "player_resources", saved.getId(),
                "Updated self-reported HP/MP/Stamina/Energy/Focus indicators");
        return ResponseEntity.ok(ApiResponse.ok("Resource indicators updated", saved));
    }

    // --- 2. Physical Measurements, Readiness & Exercise Performance ---

    @GetMapping("/physical")
    public ResponseEntity<ApiResponse<PhysicalStatusRecord>> getPhysicalStatus() {
        String userId = auditLogService.currentUserId();
        PhysicalStatusRecord record = physicalRepository.findByUserId(userId).orElseGet(() -> {
            PhysicalStatusRecord empty = new PhysicalStatusRecord();
            empty.setUserId(userId);
            return empty;
        });
        return ResponseEntity.ok(ApiResponse.ok(record));
    }

    @PutMapping("/physical/measurements")
    public ResponseEntity<ApiResponse<PhysicalStatusRecord>> updatePhysicalMeasurements(@RequestBody PhysicalStatusRecord req) {
        String userId = auditLogService.currentUserId();
        PhysicalStatusRecord record = physicalRepository.findByUserId(userId).orElseGet(() -> {
            PhysicalStatusRecord created = new PhysicalStatusRecord();
            created.setUserId(userId);
            return created;
        });

        record.setHeightCm(req.getHeightCm());
        record.setWeightKg(req.getWeightKg());
        record.setChestCm(req.getChestCm());
        record.setWaistCm(req.getWaistCm());
        record.setRestingHeartRate(req.getRestingHeartRate());
        record.setDailySteps(req.getDailySteps());
        record.setWalkingDistanceKm(req.getWalkingDistanceKm());
        record.setRunningDistanceKm(req.getRunningDistanceKm());
        record.setRunningTimeMinutes(req.getRunningTimeMinutes());
        record.setSleepDurationHours(req.getSleepDurationHours());
        record.setWorkoutFrequencyPerWeek(req.getWorkoutFrequencyPerWeek());
        if (req.getTrainingLevel() != null && !req.getTrainingLevel().isBlank()) {
            record.setTrainingLevel(req.getTrainingLevel());
        }
        record.setEquipmentAvailable(req.getEquipmentAvailable());
        record.setDaysAvailablePerWeek(req.getDaysAvailablePerWeek());
        record.setPreferredDurationMinutes(req.getPreferredDurationMinutes());
        record.setLimitationsOrInjuries(req.getLimitationsOrInjuries());
        record.setNotes(req.getNotes());
        record.setUpdatedAt(Instant.now());

        PhysicalStatusRecord saved = physicalRepository.save(record);
        auditLogService.record(userId, "PHYSICAL_MEASUREMENTS_UPDATED", "physical_statuses", saved.getId(),
                "Updated physical measurements and training readiness");
        return ResponseEntity.ok(ApiResponse.ok("Physical measurements saved", saved));
    }

    @PostMapping("/physical/exercises")
    public ResponseEntity<ApiResponse<PhysicalStatusRecord>> logExercise(@RequestBody PhysicalStatusRecord.ExercisePerformanceEntry entry) {
        if (entry.getExerciseName() == null || entry.getExerciseName().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Exercise name is required");
        }
        String userId = auditLogService.currentUserId();
        PhysicalStatusRecord record = physicalRepository.findByUserId(userId).orElseGet(() -> {
            PhysicalStatusRecord created = new PhysicalStatusRecord();
            created.setUserId(userId);
            return created;
        });

        entry.setId(UUID.randomUUID().toString());
        entry.setRecordedAt(Instant.now());
        if (record.getExerciseLogs() == null) {
            record.setExerciseLogs(new ArrayList<>());
        }
        record.getExerciseLogs().add(0, entry);
        record.setUpdatedAt(Instant.now());

        PhysicalStatusRecord saved = physicalRepository.save(record);
        auditLogService.record(userId, "EXERCISE_LOGGED", "physical_statuses", saved.getId(),
                "Logged exercise performance: " + entry.getExerciseName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Exercise performance recorded", saved));
    }

    // --- 3. Anna University B.E. Academic Record ---

    @GetMapping("/academic")
    public ResponseEntity<ApiResponse<AcademicRecord>> getAcademicRecord() {
        String userId = auditLogService.currentUserId();
        AcademicRecord record = academicRepository.findByUserId(userId).orElseGet(() -> {
            AcademicRecord empty = new AcademicRecord();
            empty.setUserId(userId);
            return empty;
        });
        return ResponseEntity.ok(ApiResponse.ok(record));
    }

    @PutMapping("/academic")
    public ResponseEntity<ApiResponse<AcademicRecord>> saveAcademicRecord(@RequestBody AcademicRecord req) {
        String userId = auditLogService.currentUserId();
        AcademicRecord record = academicRepository.findByUserId(userId).orElseGet(() -> {
            AcademicRecord created = new AcademicRecord();
            created.setUserId(userId);
            return created;
        });

        if (req.getUniversity() != null && !req.getUniversity().isBlank()) record.setUniversity(req.getUniversity().trim());
        if (req.getDegree() != null && !req.getDegree().isBlank()) record.setDegree(req.getDegree().trim());
        record.setDepartment(req.getDepartment());
        record.setCurrentSemester(req.getCurrentSemester());
        record.setAcademicYear(req.getAcademicYear());
        record.setCgpa(req.getCgpa());
        record.setBacklogs(req.getBacklogs());
        record.setAttendancePercent(req.getAttendancePercent());
        if (req.getSubjects() != null) {
            for (AcademicRecord.SubjectEntry s : req.getSubjects()) {
                if (s.getId() == null || s.getId().isBlank()) {
                    s.setId(UUID.randomUUID().toString());
                }
            }
            record.setSubjects(req.getSubjects());
        }
        record.setUpdatedAt(Instant.now());

        AcademicRecord saved = academicRepository.save(record);
        auditLogService.record(userId, "ACADEMIC_RECORD_UPDATED", "academic_records", saved.getId(),
                "Updated Anna University academic record");
        return ResponseEntity.ok(ApiResponse.ok("Academic record saved", saved));
    }

    // --- 4. Government Examination Progression ---

    @GetMapping("/gov-exams")
    public ResponseEntity<ApiResponse<List<GovExamRecord>>> listGovExams() {
        return ResponseEntity.ok(ApiResponse.ok(govExamRepository.findByUserIdOrderByUpdatedAtDesc(auditLogService.currentUserId())));
    }

    @PostMapping("/gov-exams")
    public ResponseEntity<ApiResponse<GovExamRecord>> createGovExam(@RequestBody GovExamRecord req) {
        if (req.getExamName() == null || req.getExamName().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Exam name is required");
        }
        String userId = auditLogService.currentUserId();
        String normName = req.getExamName().trim();
        String normYear = req.getTargetYear() == null ? "" : req.getTargetYear().trim();
        boolean exists = govExamRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .anyMatch(e -> e.getExamName() != null
                        && e.getExamName().trim().equalsIgnoreCase(normName)
                        && (e.getTargetYear() == null ? "" : e.getTargetYear().trim()).equalsIgnoreCase(normYear));
        if (exists) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "\"" + normName + "\"" + (normYear.isEmpty() ? "" : " (" + normYear + ")") + " target is already added.");
        }
        req.setId(null);
        req.setUserId(userId);
        req.setExamName(normName);
        req.setTargetYear(normYear.isEmpty() ? null : normYear);
        req.setUpdatedAt(Instant.now());
        GovExamRecord saved = govExamRepository.save(req);
        auditLogService.record(userId, "GOV_EXAM_ADDED", "gov_exams", saved.getId(), "Added exam track " + saved.getExamName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Examination track created", saved));
    }

    @PutMapping("/gov-exams/{id}")
    public ResponseEntity<ApiResponse<GovExamRecord>> updateGovExam(@PathVariable String id, @RequestBody GovExamRecord req) {
        String userId = auditLogService.currentUserId();
        GovExamRecord existing = govExamRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Exam track not found"));
        if (req.getExamName() != null && !req.getExamName().isBlank()) existing.setExamName(req.getExamName().trim());
        existing.setTargetYear(req.getTargetYear());
        existing.setTotalTopics(req.getTotalTopics());
        existing.setTopicsCompleted(req.getTopicsCompleted());
        existing.setRevisionCount(req.getRevisionCount());
        existing.setPracticeQuestions(req.getPracticeQuestions());
        existing.setCorrectAnswers(req.getCorrectAnswers());
        existing.setIncorrectAnswers(req.getIncorrectAnswers());
        existing.setMockTestCount(req.getMockTestCount());
        existing.setLatestMockScore(req.getLatestMockScore());
        existing.setBestMockScore(req.getBestMockScore());
        existing.setMockTestRank(req.getMockTestRank());
        existing.setPyqCompleted(req.getPyqCompleted());
        existing.setCurrentAffairsCount(req.getCurrentAffairsCount());
        existing.setWeakAreas(req.getWeakAreas());
        existing.setUpdatedAt(Instant.now());
        return ResponseEntity.ok(ApiResponse.ok("Examination track updated", govExamRepository.save(existing)));
    }

    @DeleteMapping("/gov-exams/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteGovExam(@PathVariable String id) {
        String userId = auditLogService.currentUserId();
        GovExamRecord existing = govExamRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Exam track not found"));
        govExamRepository.delete(existing);
        return ResponseEntity.ok(ApiResponse.ok("Examination track removed", null));
    }

    // --- 5. India Government Job Tracker (Tamil Nadu Priority) ---

    @GetMapping("/gov-jobs")
    public ResponseEntity<ApiResponse<List<GovJobRecord>>> listGovJobs() {
        return ResponseEntity.ok(ApiResponse.ok(govJobRepository.findByUserIdOrderByUpdatedAtDesc(auditLogService.currentUserId())));
    }

    @PostMapping("/gov-jobs")
    public ResponseEntity<ApiResponse<GovJobRecord>> createGovJob(@RequestBody GovJobRecord req) {
        if (req.getRecruitmentName() == null || req.getRecruitmentName().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Recruitment name is required");
        }
        String userId = auditLogService.currentUserId();
        String normName = req.getRecruitmentName().trim();
        String normBoard = req.getBoard() == null ? "" : req.getBoard().trim();
        boolean exists = govJobRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .anyMatch(j -> j.getRecruitmentName() != null
                        && j.getRecruitmentName().trim().equalsIgnoreCase(normName)
                        && (j.getBoard() == null ? "" : j.getBoard().trim()).equalsIgnoreCase(normBoard));
        if (exists) {
            throw new BusinessException(HttpStatus.CONFLICT, "\"" + normName + "\" is already added.");
        }
        req.setId(null);
        req.setUserId(userId);
        req.setRecruitmentName(normName);
        req.setUpdatedAt(Instant.now());
        GovJobRecord saved = govJobRepository.save(req);
        auditLogService.record(userId, "GOV_JOB_ADDED", "gov_jobs", saved.getId(), "Tracked recruitment " + saved.getRecruitmentName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Government job added", saved));
    }

    @PutMapping("/gov-jobs/{id}")
    public ResponseEntity<ApiResponse<GovJobRecord>> updateGovJob(@PathVariable String id, @RequestBody GovJobRecord req) {
        String userId = auditLogService.currentUserId();
        GovJobRecord existing = govJobRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Government job not found"));
        if (req.getRecruitmentName() != null && !req.getRecruitmentName().isBlank()) {
            existing.setRecruitmentName(req.getRecruitmentName().trim());
        }
        existing.setDepartment(req.getDepartment());
        if (req.getRegion() != null) existing.setRegion(req.getRegion());
        if (req.getBoard() != null) existing.setBoard(req.getBoard());
        existing.setApplicationStartDate(req.getApplicationStartDate());
        existing.setApplicationEndDate(req.getApplicationEndDate());
        existing.setQualification(req.getQualification());
        existing.setAgeLimit(req.getAgeLimit());
        existing.setVacancies(req.getVacancies());
        existing.setSalary(req.getSalary());
        existing.setOfficialNotificationUrl(req.getOfficialNotificationUrl());
        if (req.getEligibilityStatus() != null) existing.setEligibilityStatus(req.getEligibilityStatus());
        if (req.getApplicationStatus() != null) existing.setApplicationStatus(req.getApplicationStatus());
        existing.setVerifiedOfficial(req.isVerifiedOfficial());
        existing.setNotes(req.getNotes());
        existing.setUpdatedAt(Instant.now());
        return ResponseEntity.ok(ApiResponse.ok("Government job updated", govJobRepository.save(existing)));
    }

    @DeleteMapping("/gov-jobs/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteGovJob(@PathVariable String id) {
        String userId = auditLogService.currentUserId();
        GovJobRecord existing = govJobRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Government job not found"));
        govJobRepository.delete(existing);
        return ResponseEntity.ok(ApiResponse.ok("Government job removed", null));
    }

    private Integer clamp(Integer value) {
        if (value == null) return null;
        return Math.max(0, Math.min(100, value));
    }

    private Integer avg(Integer... values) {
        int sum = 0;
        int count = 0;
        for (Integer v : values) {
            if (v != null) {
                sum += v;
                count++;
            }
        }
        return count == 0 ? null : Math.round(sum / (float) count);
    }
}
