package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.WorkoutRecord;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.FitnessService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/workouts")
public class WorkoutController {

    private final FitnessService fitnessService;
    private final AuditLogService auditLogService;

    public WorkoutController(FitnessService fitnessService, AuditLogService auditLogService) {
        this.fitnessService = fitnessService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/readiness")
    public ResponseEntity<ApiResponse<WorkoutRecord>> getReadiness() {
        return ResponseEntity.ok(ApiResponse.ok(fitnessService.getReadiness(auditLogService.currentUserId())));
    }

    @PutMapping("/readiness")
    public ResponseEntity<ApiResponse<WorkoutRecord>> saveReadiness(@Valid @RequestBody RpgDtos.FitnessReadinessRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Fitness readiness saved",
                fitnessService.saveReadiness(auditLogService.currentUserId(), req)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<WorkoutRecord>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(fitnessService.listWorkouts(auditLogService.currentUserId())));
    }

    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<WorkoutRecord>> generate(@RequestBody(required = false) RpgDtos.GenerateWorkoutRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Progressive workout generated",
                fitnessService.generateWorkout(auditLogService.currentUserId(), req)));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<Map<String, Object>>> complete(@PathVariable String id,
                                                                     @Valid @RequestBody RpgDtos.CompleteWorkoutRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Workout session logged",
                fitnessService.completeWorkout(auditLogService.currentUserId(), id, req)));
    }
}
