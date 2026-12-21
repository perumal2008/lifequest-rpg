package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.TrainingSession;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.TrainingEngineService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/training")
public class TrainingController {

    private final TrainingEngineService trainingEngineService;
    private final AuditLogService auditLogService;

    public TrainingController(TrainingEngineService trainingEngineService, AuditLogService auditLogService) {
        this.trainingEngineService = trainingEngineService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<Map<String, Object>>> dashboard() {
        return ResponseEntity.ok(ApiResponse.ok(trainingEngineService.getDashboard(auditLogService.currentUserId())));
    }

    @PutMapping("/today/selection")
    public ResponseEntity<ApiResponse<TrainingSession>> selectToday(@Valid @RequestBody RpgDtos.TrainingSelectionRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Today's workout selection saved",
                trainingEngineService.selectToday(auditLogService.currentUserId(), req)));
    }

    @PutMapping("/rotation")
    public ResponseEntity<ApiResponse<Map<String, Object>>> saveRotation(@RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(ApiResponse.ok("Weekly workout rotation saved",
                trainingEngineService.saveWeeklyRotation(auditLogService.currentUserId(), req)));
    }

    @PostMapping("/assessment")
    public ResponseEntity<ApiResponse<Map<String, Object>>> saveAssessment(@RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(ApiResponse.ok("Baseline assessment saved",
                trainingEngineService.saveAssessment(auditLogService.currentUserId(), req)));
    }

    @PostMapping("/sessions/{id}/warmup")
    public ResponseEntity<ApiResponse<TrainingSession>> completeWarmup(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Warm-up logged",
                trainingEngineService.completeWarmup(auditLogService.currentUserId(), id)));
    }

    @PostMapping("/sessions/{id}/pause")
    public ResponseEntity<ApiResponse<TrainingSession>> pause(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Workout paused",
                trainingEngineService.pauseSession(auditLogService.currentUserId(), id)));
    }

    @PostMapping("/sessions/{id}/resume")
    public ResponseEntity<ApiResponse<TrainingSession>> resume(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Workout resumed",
                trainingEngineService.resumeSession(auditLogService.currentUserId(), id)));
    }

    @PostMapping("/sessions/{id}/exercises/{code}/set")
    public ResponseEntity<ApiResponse<Map<String, Object>>> logSet(@PathVariable String id,
                                                                   @PathVariable String code,
                                                                   @RequestBody Map<String, Object> req) {
        int val = req.get("value") != null ? Integer.parseInt(req.get("value").toString()) : 0;
        return ResponseEntity.ok(ApiResponse.ok("Set logged",
                trainingEngineService.logExerciseSet(auditLogService.currentUserId(), id, code, val,
                        req.get("resistance") == null ? null : req.get("resistance").toString())));
    }

    @PostMapping("/sessions/{id}/exercises/{code}/skip")
    public ResponseEntity<ApiResponse<TrainingSession>> skip(@PathVariable String id, @PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.ok("Exercise skipped",
                trainingEngineService.skipExercise(auditLogService.currentUserId(), id, code)));
    }

    @PostMapping("/sessions/{id}/complete")
    public ResponseEntity<ApiResponse<Map<String, Object>>> complete(@PathVariable String id,
                                                                     @RequestBody(required = false) Map<String, Object> req) {
        Integer rpe = req != null && req.get("perceivedEffort") != null
                ? Integer.parseInt(req.get("perceivedEffort").toString()) : 6;
        String notes = req != null && req.get("notes") != null ? req.get("notes").toString() : null;
        return ResponseEntity.ok(ApiResponse.ok("WORKOUT COMPLETED!",
                trainingEngineService.completeSession(auditLogService.currentUserId(), id, rpe, notes)));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<TrainingSession>>> history() {
        return ResponseEntity.ok(ApiResponse.ok(trainingEngineService.getHistory(auditLogService.currentUserId())));
    }
}
